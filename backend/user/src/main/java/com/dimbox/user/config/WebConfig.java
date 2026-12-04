package com.dimbox.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${dimbox.upload.dir:./uploads/}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 相对路径要转成绝对路径，否则 file: 前缀定位不准
        String absolute = Paths.get(uploadDir).toAbsolutePath().toString();
        registry.addResourceHandler("/user/uploads/**")
                .addResourceLocations("file:" + absolute + "/");
    }
}
