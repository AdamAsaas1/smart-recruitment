package com.smartrecruitment.candidate.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8084/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - Candidate Service")
                .description("Candidats : profil, competences et depot de CV.")
                .version("1.0.0"));
    }
}
