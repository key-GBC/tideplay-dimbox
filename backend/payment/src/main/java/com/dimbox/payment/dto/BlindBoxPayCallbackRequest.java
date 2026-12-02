package com.dimbox.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 盲盒支付成功回调请求，由 payment 发给 promotion。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlindBoxPayCallbackRequest {

    /** 盲盒抽盒单号 */
    private String orderNo;

    /** 支付单号 */
    private String paymentNo;
}