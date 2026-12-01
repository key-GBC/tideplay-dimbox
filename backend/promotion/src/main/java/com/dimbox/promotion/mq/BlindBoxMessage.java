package com.dimbox.promotion.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 盲盒抽盒落库消息，携带抽盒结果快照，消费者据此写入抽盒记录。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlindBoxMessage {

    private String orderNo;

    private Long userId;

    private Long seriesId;

    private Long itemId;

    private Long skuId;

    private Integer price;

    private Integer isHidden;
}
