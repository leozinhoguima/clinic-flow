package com.clinicflow.shared.config;

import com.clinicflow.shared.web.ClinicHeaderInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** CORS liberado só para a URL do web (e localhost em desenvolvimento) e interceptor de clínica. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ClinicflowProperties properties;
    private final ClinicHeaderInterceptor clinicHeaderInterceptor;

    public WebConfig(ClinicflowProperties properties, ClinicHeaderInterceptor clinicHeaderInterceptor) {
        this.properties = properties;
        this.clinicHeaderInterceptor = clinicHeaderInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(clinicHeaderInterceptor).addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                // "Patterns" aceita URLs exatas e curingas (previews da Vercel).
                .allowedOriginPatterns(properties.cors().allowedOrigins().toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
