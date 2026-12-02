package com.dimbox.order.mq;

import com.dimbox.order.client.ProductClient;
import com.dimbox.order.client.StockOperateRequest;
import com.dimbox.order.entity.OrderOutbox;
import com.dimbox.order.mapper.OrderOutboxMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestoreMessageConsumerTest {

    @Mock
    private OrderOutboxMapper outboxMapper;

    @Mock
    private ProductClient productClient;

    @Mock
    private Channel channel;

    @InjectMocks
    private RestoreMessageConsumer consumer;

    private RestoreMessage message;
    private final long deliveryTag = 1L;

    @BeforeEach
    void setUp() {
        message = new RestoreMessage("NO-1", List.of(
                new RestoreMessage.RestoreItem(1001L, 2),
                new RestoreMessage.RestoreItem(1002L, 1)));
    }

    @Test
    void onMessage_已处理时跳过不重复回补() throws IOException {
        OrderOutbox outbox = new OrderOutbox();
        outbox.setId(1L);
        outbox.setStatus(2);
        when(outboxMapper.selectOne(any())).thenReturn(outbox);

        consumer.onMessage(message, channel, deliveryTag);

        verify(channel).basicAck(deliveryTag, false);
        verify(productClient, never()).restore(any());
    }

    @Test
    void onMessage_回补成功时逐个restore并标记已处理() throws IOException {
        OrderOutbox outbox = new OrderOutbox();
        outbox.setId(1L);
        outbox.setStatus(1);
        when(outboxMapper.selectOne(any())).thenReturn(outbox);

        consumer.onMessage(message, channel, deliveryTag);

        verify(productClient).restore(new StockOperateRequest(1001L, 2));
        verify(productClient).restore(new StockOperateRequest(1002L, 1));
        verify(outboxMapper).updateById(any(OrderOutbox.class));
        verify(channel).basicAck(deliveryTag, false);
    }

    @Test
    void onMessage_回补失败时拒绝进死信() throws IOException {
        when(outboxMapper.selectOne(any())).thenReturn(null);
        doThrow(new RuntimeException("restore error"))
                .when(productClient).restore(any(StockOperateRequest.class));

        consumer.onMessage(message, channel, deliveryTag);

        verify(channel).basicNack(deliveryTag, false, false);
    }
}