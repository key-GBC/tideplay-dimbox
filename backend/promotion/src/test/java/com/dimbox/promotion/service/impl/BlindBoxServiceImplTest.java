package com.dimbox.promotion.service.impl;

import com.dimbox.common.exception.BizException;
import com.dimbox.common.result.Result;
import com.dimbox.promotion.client.CreatePaymentRequest;
import com.dimbox.promotion.client.PaymentClient;
import com.dimbox.promotion.client.PaymentInfoResponse;
import com.dimbox.promotion.client.ProductClient;
import com.dimbox.promotion.client.StockOperateRequest;
import com.dimbox.promotion.dto.blindbox.DrawResponseDto;
import com.dimbox.promotion.entity.BlindBoxItem;
import com.dimbox.promotion.entity.BlindBoxOrder;
import com.dimbox.promotion.entity.BlindBoxSeries;
import com.dimbox.promotion.enums.PromotionErrorCode;
import com.dimbox.promotion.mapper.BlindBoxItemMapper;
import com.dimbox.promotion.mapper.BlindBoxOrderMapper;
import com.dimbox.promotion.mapper.BlindBoxSeriesMapper;
import com.dimbox.promotion.mq.BlindBoxMessage;
import com.dimbox.promotion.mq.BlindBoxMessageProducer;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlindBoxServiceImplTest {

    @Mock
    private BlindBoxSeriesMapper seriesMapper;
    @Mock
    private BlindBoxItemMapper itemMapper;
    @Mock
    private BlindBoxOrderMapper orderMapper;
    @Mock
    private ProductClient productClient;
    @Mock
    private BlindBoxMessageProducer blindBoxMessageProducer;
    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private BlindBoxServiceImpl blindBoxService;

    private BlindBoxSeries series;

    @BeforeEach
    void setUp() {
        series = new BlindBoxSeries();
        series.setId(1L);
        series.setName("测试系列");
        series.setPrice(5900);
        series.setStatus(1);
    }

    @Test
    void drawBlindbox_成功时创建抽盒单和支付单() {
        when(seriesMapper.selectById(1L)).thenReturn(series);
        PaymentInfoResponse payment = new PaymentInfoResponse();
        payment.setPaymentNo("P-1");
        when(paymentClient.create(anyLong(), any(CreatePaymentRequest.class))).thenReturn(Result.success(payment));

        DrawResponseDto result = blindBoxService.drawBlindbox(200L, 1L);

        assertThat(result.getOrderNo()).isNotBlank();
        assertThat(result.getPaymentNo()).isEqualTo("P-1");
        verify(orderMapper).insert(any(BlindBoxOrder.class));
        verify(paymentClient).create(anyLong(), any(CreatePaymentRequest.class));
        verify(productClient, never()).deduct(any());
    }

    @Test
    void drawBlindbox_系列不存在时抛异常() {
        when(seriesMapper.selectById(1L)).thenReturn(null);

        assertThatThrownBy(() -> blindBoxService.drawBlindbox(200L, 1L))
                .isInstanceOf(BizException.class)
                .hasMessage(PromotionErrorCode.BLINDBOX_SERIES_NOT_FOUND.getMessage());
    }

    @Test
    void payCallback_成功时抽款式扣库存发消息() {
        when(orderMapper.selectOne(any())).thenReturn(order(1L, 1));
        when(itemMapper.selectList(any())).thenReturn(List.of(item(1L, 100L, 10000)));

        blindBoxService.payCallback("NO-1", "P-1");

        verify(productClient).deduct(any(StockOperateRequest.class));
        verify(blindBoxMessageProducer).send(any(BlindBoxMessage.class));
        verify(orderMapper).updateById(any(BlindBoxOrder.class));
    }

    @Test
    void payCallback_已抽时跳过() {
        when(orderMapper.selectOne(any())).thenReturn(order(1L, 2));

        blindBoxService.payCallback("NO-1", "P-1");

        verify(productClient, never()).deduct(any());
        verify(blindBoxMessageProducer, never()).send(any());
    }

    @Test
    void payCallback_库存不足时抛异常() {
        FeignException feignException = mock(FeignException.class);
        when(feignException.status()).thenReturn(409);
        when(orderMapper.selectOne(any())).thenReturn(order(1L, 1));
        when(itemMapper.selectList(any())).thenReturn(List.of(item(1L, 100L, 10000)));
        when(productClient.deduct(any(StockOperateRequest.class))).thenThrow(feignException);

        assertThatThrownBy(() -> blindBoxService.payCallback("NO-1", "P-1"))
                .isInstanceOf(BizException.class)
                .hasMessage(PromotionErrorCode.STOCK_NOT_ENOUGH.getMessage());
    }

    @Test
    void payCallback_发消息失败时回补库存() {
        when(orderMapper.selectOne(any())).thenReturn(order(1L, 1));
        when(itemMapper.selectList(any())).thenReturn(List.of(item(1L, 100L, 10000)));
        when(productClient.deduct(any(StockOperateRequest.class))).thenReturn(Result.success());
        doThrow(new RuntimeException("mq error")).when(blindBoxMessageProducer).send(any(BlindBoxMessage.class));

        assertThatThrownBy(() -> blindBoxService.payCallback("NO-1", "P-1"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("mq error");
        verify(productClient).restore(any(StockOperateRequest.class));
    }

    private BlindBoxOrder order(Long id, int status) {
        BlindBoxOrder order = new BlindBoxOrder();
        order.setId(id);
        order.setOrderNo("NO-1");
        order.setUserId(200L);
        order.setSeriesId(1L);
        order.setPrice(5900);
        order.setStatus(status);
        return order;
    }

    private BlindBoxItem item(Long id, Long skuId, int probability) {
        BlindBoxItem item = new BlindBoxItem();
        item.setId(id);
        item.setSeriesId(1L);
        item.setSkuId(skuId);
        item.setStyleName("款式" + id);
        item.setProbability(probability);
        item.setIsHidden(0);
        return item;
    }
}
