package com.clinicflow.shared.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Beans de infraestrutura. Um @Configuration com métodos @Bean equivale aos
 * "providers" com useFactory num módulo do Nest.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(ClinicflowProperties.class)
public class AppConfig {

    /**
     * Relógio injetável. As regras pedem "agora" ao Clock em vez de chamar
     * Instant.now() direto, então nos testes dá para congelar o tempo.
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
