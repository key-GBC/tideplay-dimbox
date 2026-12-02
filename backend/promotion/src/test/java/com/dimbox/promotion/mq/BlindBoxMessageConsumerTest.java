package com.dimbox.promotion.mq;

import com.dimbox.promotion.client.ProductClient;
import com.dimbox.promotion.client.StockOperateRequest;
import com.dimbox.promotion.entity.BlindBoxOrder;
import com.dimbox.promotion.mapper.BlindBoxOrderMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlindBoxMessageConsumerTest {

    @Mock
    private BlindBoxOrderMapper orderMapper;

    @Mock
    private ProductClient productClient;

    @Mock
    private Channel channel;

    @InjectMocks
    private BlindBoxMessageConsumer consumer;

    private BlindBoxMessage message;
    private final long deliveryTag = 1L;

    @BeforeEach
    void setUp() {
        message = new BlindBoxMessage("NO1", 1L, 1L, 10L, 100L, 6900, 0);
    }

    @Test
    void onMessage_填款式快照并标记已抽() throws IOException {
        BlindBoxOrder order = new BlindBoxOrder();
        order.setId(1L);
        order.setStatus(1);
        when(orderMapper.selectOne(any())).thenReturn(order);

        consumer.onMessage(message, channel, deliveryTag);

        verify(orderMapper).updateById(any(BlindBoxOrder.class));
        verify(channel).basicAck(deliveryTag, false);
        verify(productClient, never()).restore(any());
    }

    @Test
    void onMessage_已抽时跳过不重复更新() throws IOException {
        BlindBoxOrder order = new BlindBoxOrder();
        order.setId(1L);
        order.setStatus(2);
        when(orderMapper.selectOne(any())).thenReturn(order);

        consumer.onMessage(message, channel, deliveryTag);

        verify(channel).basicAck(deliveryTag, false);
        verify(orderMapper, never()).updateById(any(BlindBoxOrder.class));
        verify(productClient, never()).restore(any());
    }

    @Test
    void onMessage_盲盒单不存在时回补并拒绝() throws IOException {
        when(orderMapper.selectOne(any())).thenReturn(null);

        consumer.onMessage(message, channel, deliveryTag);

        verify(productClient).restore(new StockOperateRequest(100L, 1));
        verify(channel).basicNack(deliveryTag, false, false);
    }
}