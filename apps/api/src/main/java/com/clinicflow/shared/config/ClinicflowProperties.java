package com.clinicflow.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * Propriedades "clinicflow.*" do application.yml, tipadas.
 * Equivale a um ConfigService/registerAs do @nestjs/config, mas validado na subida.
 */
@ConfigurationProperties(prefix = "clinicflow")
public record ClinicflowProperties(Cors cors, Demo demo) {

    public record Cors(@DefaultValue("http://localhost:3000") List<String> allowedOrigins) {
    }

    /**
     * Usuário de demonstração (o projeto não tem login) e reset diário dos dados.
     *
     * @param dailyReset quando true, recria os dados de demonstração todo dia (usado em produção)
     * @param resetCron  expressão cron do reset
     * @param resetZone  fuso em que o cron é interpretado
     */
    public record Demo(
            @DefaultValue("Dra. Helena Silveira") String userName,
            @DefaultValue("Diretoria Clínica") String userRole,
            @DefaultValue("false") boolean dailyReset,
            @DefaultValue("0 0 4 * * *") String resetCron,
            @DefaultValue("America/Sao_Paulo") String resetZone) {

        /** Como o usuário aparece no histórico: "Dra. Helena Silveira · Diretoria Clínica". */
        public String displayName() {
            return userName + " · " + userRole;
        }
    }
}
