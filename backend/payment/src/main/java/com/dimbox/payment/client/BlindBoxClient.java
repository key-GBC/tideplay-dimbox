package com.dimbox.payment.client;

import com.dimbox.common.result.Result;
import com.dimbox.payment.dto.BlindBoxPayCallbackRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 盲盒服务客户端：支付成功后回调 promotion 触发抽盒。
 */
@FeignClient(name = "dimbox-promotion")
public interface BlindBoxClient {

    @PostMapping("/promotion/blindbox/pay-callback")
    Result<Void> payCallback(@RequestBody BlindBoxPayCallbackRequest request);

    @GetMapping("/promotion/blindbox/order/{orderNo}")
    Result<BlindBoxOrderInfo> getBlindBoxOrder(@PathVariable("orderNo") String orderNo);
}