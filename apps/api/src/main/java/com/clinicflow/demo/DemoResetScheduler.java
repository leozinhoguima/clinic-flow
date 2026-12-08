package com.clinicflow.demo;

import com.clinicflow.shared.time.TimeZones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Reset diário dos dados de demonstração, ligado só em produção
 * (DEMO_DAILY_RESET=true). Como a demo é pública e sem login, isso desfaz o que
 * os visitantes alteraram e "rola" as datas para a agenda nunca ficar vazia.
 *
 * <p>Por que não um cron às 4h? No plano gratuito do Render o servidor DORME
 * sem acessos, e um cron não dispara com ele dormindo. Então a regra é: "se os
 * dados são de um dia anterior, recria". Ela é checada na subida (quando o
 * servidor acorda) e a cada 30 min enquanto ele está acordado. Isso também
 * popula o banco vazio no primeiro deploy. Equivale ao @Cron do @nestjs/schedule
 * somado a um hook onApplicationBootstrap.
 */
@Component
@ConditionalOnBooleanProperty("clinicflow.demo.daily-reset")
public class DemoResetScheduler {

    private static final Logger log = LoggerFactory.getLogger(DemoResetScheduler.class);

    private final DemoDataSeeder seeder;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final ZoneId zone;

    public DemoResetScheduler(DemoDataSeeder seeder, JdbcTemplate jdbc, Clock clock,
                              @Value("${clinicflow.demo.reset-zone:America/Sao_Paulo}") String zone) {
        this.seeder = seeder;
        this.jdbc = jdbc;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        resetIfStale();
    }

    @Scheduled(cron = "0 */30 * * * *")
    public void periodically() {
        resetIfStale();
    }

    synchronized void resetIfStale() {
        OffsetDateTime seededAt = jdbc.queryForObject("SELECT min(created_at) FROM clinics", OffsetDateTime.class);
        Instant lastSeed = seededAt == null ? null : seededAt.toInstant();
        if (isStale(lastSeed, clock.instant(), zone)) {
            log.info("Dados de demonstração de {} estão desatualizados: recriando.", lastSeed);
            seeder.reset();
        }
    }

    /** Pura, para teste: sem dados ou dados criados num dia (local) anterior a hoje. */
    static boolean isStale(Instant lastSeed, Instant now, ZoneId zone) {
        return lastSeed == null || TimeZones.toLocalDate(lastSeed, zone).isBefore(TimeZones.today(now, zone));
    }
}
