package com.dimbox.order.mq;

import com.dimbox.order.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RestoreMessageProducer {

    public final RabbitTemplate rabbitTemplate;

    public void send(RestoreMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.ORDER_RESTORE_EXCHANGE,
                RabbitConfig.ORDER_RESTORE_ROUTING_KEY,
                message
        );
    }
}
