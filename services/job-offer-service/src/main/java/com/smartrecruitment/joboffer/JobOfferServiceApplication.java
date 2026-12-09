package com.smartrecruitment.joboffer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Offres d'emploi : publication, modification, cloture et recherche (mot-cle, ville, type de contrat). */
@SpringBootApplication
public class JobOfferServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobOfferServiceApplication.class, args);
    }
}
