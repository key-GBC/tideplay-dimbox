package com.dimbox.payment.config;

import com.dimbox.common.config.InternalAuthProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import feign.RequestInterceptor;
import feign.RequestTemplate;

@Component
@RequiredArgsConstructor
public class FeignInternalAuthInterceptor implements RequestInterceptor {

    private final InternalAuthProperties properties;

    @Override
    public void apply(RequestTemplate template) {
        template.header("X-Internal-Token", properties.getToken());
    }
}
