package com.clinicflow.demo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Reset diário dos dados de demonstração, ligado só em produção
 * (DEMO_DAILY_RESET=true). Como a demo é pública e sem login, isso desfaz o que
 * os visitantes alteraram e "rola" as datas para a agenda nunca ficar vazia.
 * Equivale ao @Cron do @nestjs/schedule.
 */
@Component
@ConditionalOnBooleanProperty("clinicflow.demo.daily-reset")
public class DemoResetScheduler {

    private final DemoDataSeeder seeder;

    public DemoResetScheduler(DemoDataSeeder seeder) {
        this.seeder = seeder;
    }

    @Scheduled(cron = "${clinicflow.demo.reset-cron:0 0 4 * * *}", zone = "${clinicflow.demo.reset-zone:America/Sao_Paulo}")
    public void resetDaily() {
        seeder.reset();
    }
}
