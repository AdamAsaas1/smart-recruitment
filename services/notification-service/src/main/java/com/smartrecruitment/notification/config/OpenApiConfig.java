package com.smartrecruitment.notification.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation Swagger : http://localhost:8087/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruitment - Notification Service")
                .description("Consomme les evenements RabbitMQ et enregistre les notifications des utilisateurs.")
                .version("1.0.0"));
    }
}
