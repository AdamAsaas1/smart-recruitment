    package com.smartrecruitment.application;

    import org.springframework.boot.SpringApplication;
    import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

    /** Candidatures et suivi de leur statut. Verifie l'offre et le candidat par OpenFeign (protege par Resilience4J) et publie des evenements RabbitMQ. */
    @SpringBootApplication
@EnableFeignClients
    public class ApplicationServiceApplication {

        public static void main(String[] args) {
            SpringApplication.run(ApplicationServiceApplication.class, args);
        }
    }
