package com.smartrecruitment.joboffer.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8083/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - JobOffer Service")
                .description("Offres d'emploi : publication, modification, cloture et recherche (mot-cle, ville, type de contrat).")
                .version("1.0.0"));
    }
}
