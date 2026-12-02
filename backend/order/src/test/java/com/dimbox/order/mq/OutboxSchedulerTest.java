package com.dimbox.order.mq;

import com.dimbox.order.entity.OrderOutbox;
import com.dimbox.order.mapper.OrderOutboxMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxSchedulerTest {

    @Mock
    private OrderOutboxMapper outboxMapper;

    @Mock
    private RestoreMessageProducer producer;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private OutboxScheduler scheduler;

    @Test
    void sendPendingMessages_发送成功时标记已发送() throws Exception {
        String payload = objectMapper.writeValueAsString(
                new RestoreMessage("NO-1", List.of(new RestoreMessage.RestoreItem(1001L, 2))));
        OrderOutbox outbox = new OrderOutbox();
        outbox.setId(1L);
        outbox.setOrderNo("NO-1");
        outbox.setPayload(payload);
        outbox.setStatus(0);
        when(outboxMapper.selectList(any())).thenReturn(List.of(outbox));

        scheduler.sendPendingMessages();

        verify(producer).send(any(RestoreMessage.class));
        verify(outboxMapper).updateById(any(OrderOutbox.class));
    }

    @Test
    void sendPendingMessages_反序列化失败时保持待发送() {
        OrderOutbox outbox = new OrderOutbox();
        outbox.setId(1L);
        outbox.setOrderNo("NO-1");
        outbox.setPayload("not-a-json");   // 非法 JSON，反序列化会抛异常
        outbox.setStatus(0);
        when(outboxMapper.selectList(any())).thenReturn(List.of(outbox));

        scheduler.sendPendingMessages();

        verify(producer, never()).send(any(RestoreMessage.class));
        verify(outboxMapper, never()).updateById(any(OrderOutbox.class));
    }
}
