package com.dimbox.promotion.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 创建支付单请求，promotion 调 payment 的 /payment/create。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreatePaymentRequest {

    private String orderNo;

    private String bizType;
}