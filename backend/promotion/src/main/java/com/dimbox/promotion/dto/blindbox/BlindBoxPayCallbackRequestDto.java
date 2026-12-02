package com.dimbox.promotion.dto.blindbox;

import lombok.Data;

/**
 * 支付成功回调请求，payment 发给 promotion。
 */
@Data
public class BlindBoxPayCallbackRequestDto {

    private String orderNo;

    private String paymentNo;
}