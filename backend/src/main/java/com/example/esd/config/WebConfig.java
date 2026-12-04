package com.example.esd.config;

import com.example.esd.security.PasswordChangeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final PasswordChangeInterceptor passwordChange;

    /** Paths a student can use before changing the emailed password. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(passwordChange).addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**", "/api/settings", "/api/me", "/api/me/password");
    }
}
