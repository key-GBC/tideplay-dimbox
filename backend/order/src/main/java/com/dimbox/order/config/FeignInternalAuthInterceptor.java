package com.dimbox.order.config;

import com.dimbox.common.config.InternalAuthProperties;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeignInternalAuthInterceptor implements RequestInterceptor {

    private final InternalAuthProperties properties;

    @Override
    public void apply(RequestTemplate template) {
        template.header("X-Internal-Token", properties.getToken());
    }
}
