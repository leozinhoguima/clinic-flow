package com.clinicflow.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metadados do Swagger (springdoc). A UI fica em /docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI clinicflowOpenApi() {
        return new OpenAPI().info(new Info()
                .title("ClinicFlow API")
                .version("v1")
                .description("""
                        API de agendamento de consultas e procedimentos para clínicas.

                        **Multiempresa:** quase todos os endpoints exigem o cabeçalho `X-Clinic-Id` \
                        (liste as clínicas em `GET /api/clinics`). Nenhum dado é devolvido ou \
                        alterado fora da clínica informada.

                        **Datas:** todos os instantes trafegam em UTC (ISO-8601, ex.: `2026-12-08T13:00:00Z`). \
                        Cada unidade informa o seu fuso (`timezone`) para a interface exibir o horário local.

                        **Demonstração:** não há login. As mudanças de status são registradas em nome do \
                        usuário de demonstração."""));
    }
}
