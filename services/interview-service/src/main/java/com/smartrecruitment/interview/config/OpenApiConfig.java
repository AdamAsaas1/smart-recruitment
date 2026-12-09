package com.smartrecruitment.interview.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8086/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - Interview Service")
                .description("Planification des entretiens (date, mode, lieu) et publication de l'evenement interview.scheduled.")
                .version("1.0.0"));
    }
}
