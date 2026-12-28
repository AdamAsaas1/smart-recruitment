package com.smartrecruitment.joboffer.config;

import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class JobOfferDataSeeder {

    @Bean
    CommandLineRunner seedJobOffers(JobOfferRepository repository) {
        return args -> {
            if (repository.count() > 0) return;

            JobOffer j1 = new JobOffer();
            j1.setTitle("Ingénieur Backend Java / Spring Boot");
            j1.setDescription("Conception de microservices résilients avec Spring Boot 3, RabbitMQ, PostgreSQL et Keycloak.");
            j1.setCompanyId(1L);
            j1.setCompanyName("TechNova Maroc");
            j1.setRecruiterId(1L);
            j1.setLocation("Casablanca");
            j1.setContractType(JobOffer.ContractType.CDI);
            j1.setRemoteMode(JobOffer.RemoteMode.HYBRID);
            j1.setSalaryMin(18000);
            j1.setSalaryMax(26000);
            j1.setRequiredSkills(List.of("Java 21", "Spring Boot", "RabbitMQ", "PostgreSQL"));
            j1.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            j1.setPublishedAt(Instant.now().minus(5, ChronoUnit.DAYS));
            j1.setExpiresAt(Instant.now().plus(25, ChronoUnit.DAYS));

            JobOffer j2 = new JobOffer();
            j2.setTitle("Architecte API & GraphQL");
            j2.setDescription("Mise en place de schémas GraphQL, API Gateway Spring Cloud et sécurité OAuth2/OIDC.");
            j2.setCompanyId(1L);
            j2.setCompanyName("TechNova Maroc");
            j2.setRecruiterId(1L);
            j2.setLocation("Rabat");
            j2.setContractType(JobOffer.ContractType.CDI);
            j2.setRemoteMode(JobOffer.RemoteMode.REMOTE);
            j2.setSalaryMin(22000);
            j2.setSalaryMax(32000);
            j2.setRequiredSkills(List.of("GraphQL", "Spring Cloud", "Keycloak", "Docker"));
            j2.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            j2.setPublishedAt(Instant.now().minus(3, ChronoUnit.DAYS));
            j2.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));

            JobOffer j3 = new JobOffer();
            j3.setTitle("Développeur Fullstack React / Spring");
            j3.setDescription("Développement de portails RH modernes et tableaux de bord analytiques temps réel.");
            j3.setCompanyId(2L);
            j3.setCompanyName("Atlas Digital");
            j3.setRecruiterId(2L);
            j3.setLocation("Tanger");
            j3.setContractType(JobOffer.ContractType.CDD);
            j3.setRemoteMode(JobOffer.RemoteMode.ONSITE);
            j3.setSalaryMin(14000);
            j3.setSalaryMax(19000);
            j3.setRequiredSkills(List.of("React", "TypeScript", "Spring Boot", "REST"));
            j3.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            j3.setPublishedAt(Instant.now().minus(2, ChronoUnit.DAYS));
            j3.setExpiresAt(Instant.now().plus(20, ChronoUnit.DAYS));

            JobOffer j4 = new JobOffer();
            j4.setTitle("Ingénieur Data & Spring Batch");
            j4.setDescription("Traitement de flux périodiques, reporting automatisé et pipelines ETL.");
            j4.setCompanyId(2L);
            j4.setCompanyName("Atlas Digital");
            j4.setRecruiterId(2L);
            j4.setLocation("Casablanca");
            j4.setContractType(JobOffer.ContractType.FREELANCE);
            j4.setRemoteMode(JobOffer.RemoteMode.REMOTE);
            j4.setSalaryMin(20000);
            j4.setSalaryMax(28000);
            j4.setRequiredSkills(List.of("Spring Batch", "Java", "PostgreSQL", "Docker"));
            j4.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            j4.setPublishedAt(Instant.now().minus(1, ChronoUnit.DAYS));
            j4.setExpiresAt(Instant.now().plus(15, ChronoUnit.DAYS));

            JobOffer j5 = new JobOffer();
            j5.setTitle("Stage PFE — Développement Microservices");
            j5.setDescription("Participation à l'architecture événementielle RabbitMQ et tests automatisés.");
            j5.setCompanyId(1L);
            j5.setCompanyName("TechNova Maroc");
            j5.setRecruiterId(1L);
            j5.setLocation("Casablanca");
            j5.setContractType(JobOffer.ContractType.INTERNSHIP);
            j5.setRemoteMode(JobOffer.RemoteMode.HYBRID);
            j5.setSalaryMin(4000);
            j5.setSalaryMax(6000);
            j5.setRequiredSkills(List.of("Java", "Spring Boot", "Git", "Docker"));
            j5.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            j5.setPublishedAt(Instant.now());
            j5.setExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS)); // prête pour démo Spring Batch expiration

            repository.saveAll(List.of(j1, j2, j3, j4, j5));
        };
    }
}
