package com.smartrecruitment.application.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8085/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - Application Service")
                .description("Candidatures et suivi de leur statut. Verifie l'offre et le candidat par OpenFeign (protege par Resilience4J) et publie des evenements RabbitMQ.")
                .version("1.0.0"));
    }
}
