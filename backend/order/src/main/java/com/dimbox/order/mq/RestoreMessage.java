package com.dimbox.order.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 库存回补消息：携带订单号与回补明细，outbox.payload 与 MQ 消息体共用此结构。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestoreMessage {

    private String orderNo;

    private List<RestoreItem> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RestoreItem implements Serializable {

        private Long skuId;

        private Integer quantity;
    }
}
