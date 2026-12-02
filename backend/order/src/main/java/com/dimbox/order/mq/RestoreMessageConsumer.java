package com.dimbox.order.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimbox.order.client.ProductClient;
import com.dimbox.order.client.StockOperateRequest;
import com.dimbox.order.config.RabbitConfig;
import com.dimbox.order.entity.OrderOutbox;
import com.dimbox.order.mapper.OrderOutboxMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class RestoreMessageConsumer {

    private final OrderOutboxMapper orderOutboxMapper;
    private final ProductClient productClient;

    @RabbitListener(queues = RabbitConfig.ORDER_RESTORE_QUEUE)
    public void onMessage(RestoreMessage message,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        OrderOutbox outbox = orderOutboxMapper.selectOne(
                new LambdaQueryWrapper<OrderOutbox>()
                        .eq(OrderOutbox::getOrderNo, message.getOrderNo()));

        if (outbox != null && outbox.getStatus() != null && outbox.getStatus() == 2) {
            channel.basicAck(deliveryTag, false);
            return;
        }

        try {
            for (RestoreMessage.RestoreItem item : message.getItems()) {
                productClient.restore(new StockOperateRequest(item.getSkuId(), item.getQuantity()));
            }
            if (outbox != null) {
                OrderOutbox update = new OrderOutbox();
                update.setId(outbox.getId());
                update.setStatus(2);
                orderOutboxMapper.updateById(update);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("库存回补失败，orderNo={}", message.getOrderNo(), e);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
