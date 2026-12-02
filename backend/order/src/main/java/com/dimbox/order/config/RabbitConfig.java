package com.dimbox.order.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 订单服务 RabbitMQ 配置：库存回补队列与死信绑定。
 */
@Configuration
public class RabbitConfig {

    public static final String ORDER_RESTORE_EXCHANGE = "order.restore.exchange";
    public static final String ORDER_RESTORE_QUEUE = "order.restore.queue";
    public static final String ORDER_RESTORE_ROUTING_KEY = "order.restore";

    public static final String ORDER_RESTORE_DLX_EXCHANGE = "order.restore.dlx.exchange";
    public static final String ORDER_RESTORE_DLX_QUEUE = "order.restore.dlx.queue";
    public static final String ORDER_RESTORE_DLX_ROUTING_KEY = "order.restore.dlx";

    @Bean
    public Queue orderRestoreQueue() {
        return QueueBuilder.durable(ORDER_RESTORE_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDER_RESTORE_DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ORDER_RESTORE_DLX_ROUTING_KEY)
                .build();
    }

    @Bean
    public TopicExchange orderRestoreExchange() {
        return new TopicExchange(ORDER_RESTORE_EXCHANGE);
    }

    @Bean
    public DirectExchange orderRestoreDlxExchange() {
        return new DirectExchange(ORDER_RESTORE_DLX_EXCHANGE);
    }

    @Bean
    public Queue orderRestoreDlxQueue() {
        return new Queue(ORDER_RESTORE_DLX_QUEUE, true);
    }

    @Bean
    public Binding orderRestoreBinding() {
        return BindingBuilder.bind(orderRestoreQueue())
                .to(orderRestoreExchange())
                .with(ORDER_RESTORE_ROUTING_KEY);
    }

    @Bean
    public Binding orderRestoreDlxBinding() {
        return BindingBuilder.bind(orderRestoreDlxQueue())
                .to(orderRestoreDlxExchange())
                .with(ORDER_RESTORE_DLX_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
