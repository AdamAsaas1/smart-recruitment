package com.smartrecruitment.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree unique de l'application (port 8080).
 * Les routes et le CORS sont definis dans config-repo/api-gateway.yml.
 * A faire (chef de projet) : filtre global de verification du JWT -> package security.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
