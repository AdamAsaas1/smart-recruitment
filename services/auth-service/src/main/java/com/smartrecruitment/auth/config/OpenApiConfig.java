package com.smartrecruitment.auth.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8081/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - Auth Service")
                .description("Comptes utilisateurs, inscription, connexion, emission des jetons JWT et roles (CANDIDATE, RECRUITER, ADMIN).")
                .version("1.0.0"));
    }
}
