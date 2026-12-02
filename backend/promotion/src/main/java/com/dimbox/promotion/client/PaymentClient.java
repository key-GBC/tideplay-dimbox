package com.dimbox.promotion.client;

import com.dimbox.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * 支付服务客户端：盲盒抽盒创建支付单。
 */
@FeignClient(name = "dimbox-payment")
public interface PaymentClient {

    @PostMapping("/payment/create")
    Result<PaymentInfoResponse> create(@RequestHeader("X-User-Id") Long userId,
                                       @RequestBody CreatePaymentRequest request);
}