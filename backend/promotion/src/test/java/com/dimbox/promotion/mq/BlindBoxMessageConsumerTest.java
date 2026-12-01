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
import org.springframework.dao.DuplicateKeyException;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class BlindBoxMessageConsumerTest {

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
    void onMessage_落库成功时确认且不回补() throws IOException {
        consumer.onMessage(message, channel, deliveryTag);

        verify(channel).basicAck(deliveryTag, false);
        verify(productClient, never()).restore(any());
    }

    @Test
    void onMessage_重复消息时确认并丢弃() throws IOException {
        doThrow(new DuplicateKeyException("dup")).when(orderMapper).insert(any(BlindBoxOrder.class));

        consumer.onMessage(message, channel, deliveryTag);

        verify(channel).basicAck(deliveryTag, false);
        verify(productClient, never()).restore(any());
    }

    @Test
    void onMessage_落库失败时回补库存并拒绝() throws IOException {
        doThrow(new RuntimeException("db error")).when(orderMapper).insert(any(BlindBoxOrder.class));

        consumer.onMessage(message, channel, deliveryTag);

        verify(productClient).restore(new StockOperateRequest(100L, 1));
        verify(channel).basicNack(deliveryTag, false, false);
    }
}
