package com.clinicflow.demo;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Roda uma vez na subida quando o perfil "seed" está ativo:
 * {@code ./mvnw spring-boot:run -Dspring-boot.run.profiles=seed}.
 * Um @Profile funciona como registrar um provider do Nest só em certo ambiente.
 */
@Component
@Profile("seed")
public class DemoSeedRunner implements ApplicationRunner {

    private final DemoDataSeeder seeder;

    public DemoSeedRunner(DemoDataSeeder seeder) {
        this.seeder = seeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        seeder.reset();
    }
}
