package com.prithesh.ragchatbot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;
    private final int rateLimitPerMinute;

    public WebConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins,
                     @Value("${app.rate-limit.per-minute:30}") int rateLimitPerMinute) {
        this.allowedOrigins = allowedOrigins;
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "OPTIONS");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RateLimitInterceptor(rateLimitPerMinute)).addPathPatterns("/api/**");
    }
}
