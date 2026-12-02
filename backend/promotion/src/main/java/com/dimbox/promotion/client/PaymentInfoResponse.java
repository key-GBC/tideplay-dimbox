package com.dimbox.promotion.client;

import lombok.Data;

/**
 * payment 返回的支付单信息。
 */
@Data
public class PaymentInfoResponse {

    private String paymentNo;

    private String orderNo;

    private Integer amount;

    private Integer status;
}