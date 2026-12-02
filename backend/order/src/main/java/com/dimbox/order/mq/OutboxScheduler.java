package com.dimbox.order.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimbox.order.entity.OrderOutbox;
import com.dimbox.order.mapper.OrderOutboxMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxScheduler {

    private final OrderOutboxMapper orderOutboxMapper;
    private final ObjectMapper objectMapper;
    private final RestoreMessageProducer restoreMessageProducer;

    @Scheduled(fixedDelay = 5000)
    public void sendPendingMessages() {
        List<OrderOutbox> pending = orderOutboxMapper.selectList(
                new LambdaQueryWrapper<OrderOutbox>().eq(OrderOutbox::getStatus, 0));
        for (OrderOutbox outbox : pending) {
            try {
                RestoreMessage message = objectMapper.readValue(outbox.getPayload(), RestoreMessage.class);
                restoreMessageProducer.send(message);
                OrderOutbox update = new OrderOutbox();
                update.setId(outbox.getId());
                update.setStatus(1);
                orderOutboxMapper.updateById(update);
            } catch (Exception e) {
                // 保持 status=0，等待下一次调度重试
                log.error("发送回补消息失败，orderNo={}", outbox.getOrderNo(), e);
            }
        }
    }
}
