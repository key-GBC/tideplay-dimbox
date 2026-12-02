package com.dimbox.promotion.mq;

import com.dimbox.promotion.client.ProductClient;
import com.dimbox.promotion.client.StockOperateRequest;
import com.dimbox.promotion.config.RabbitConfig;
import com.dimbox.promotion.entity.BlindBoxOrder;
import com.dimbox.promotion.mapper.BlindBoxOrderMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;


/**
 * 盲盒抽盒落库消费者：异步写入抽盒记录，失败时回补库存并转入死信。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlindBoxMessageConsumer {

    private final BlindBoxOrderMapper blindBoxOrderMapper;
    private final ProductClient productClient;

    @RabbitListener(queues = RabbitConfig.BLINDBOX_QUEUE)
    public void onMessage(BlindBoxMessage message,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            BlindBoxOrder order = blindBoxOrderMapper.selectOne(new LambdaQueryWrapper<BlindBoxOrder>()
                    .eq(BlindBoxOrder::getOrderNo, message.getOrderNo()));
            if (order == null) {
                throw new RuntimeException("盲盒单不存在: " + message.getOrderNo());
            }
            // 幂等：已抽过直接确认
            if (order.getStatus() != null && order.getStatus() == 2) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            // 填款式快照 + 标记已抽
            BlindBoxOrder update = new BlindBoxOrder();
            update.setId(order.getId());
            update.setItemId(message.getItemId());
            update.setSkuId(message.getSkuId());
            update.setIsHidden(message.getIsHidden());
            update.setStatus(2);
            blindBoxOrderMapper.updateById(update);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            // 落库失败：回补库存，拒绝消息（requeue=false，转入死信队列）
            log.error("抽盒记录落库失败，orderNo={}", message.getOrderNo(), e);
            restoreStock(message.getSkuId());
            channel.basicNack(deliveryTag, false, false);
        }
    }


    private void restoreStock(Long skuId) {
        try {
            productClient.restore(new StockOperateRequest(skuId, 1));
        } catch (Exception e) {
            log.error("抽盒库存回补失败，skuId={}", skuId, e);
        }
    }
}
