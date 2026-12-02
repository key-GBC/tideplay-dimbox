package com.dimbox.payment.client;

import lombok.Data;

/**
 * promotion 返回的盲盒抽盒单信息，字段与 BlindBoxOrder 对齐。
 */
@Data
public class BlindBoxOrderInfo {

    private String orderNo;

    private Long userId;

    private Integer status;

    private Integer price;
}