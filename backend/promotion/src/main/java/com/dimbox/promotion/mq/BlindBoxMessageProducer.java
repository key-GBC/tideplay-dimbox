package com.dimbox.promotion.mq;

import com.dimbox.promotion.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 盲盒抽盒消息生产者：抽盒成功后将落库任务投递给 MQ 异步处理。
 */
@Component
@RequiredArgsConstructor
public class BlindBoxMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    public void send(BlindBoxMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.BLINDBOX_EXCHANGE,
                RabbitConfig.BLINDBOX_ROUTING_KEY,
                message);
    }
}
