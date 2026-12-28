package com.smartrecruitment.recruiter.config;

import com.smartrecruitment.recruiter.entity.Company;
import com.smartrecruitment.recruiter.entity.RecruiterProfile;
import com.smartrecruitment.recruiter.repository.CompanyRepository;
import com.smartrecruitment.recruiter.repository.RecruiterProfileRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class RecruiterDataSeeder {

    @Bean
    CommandLineRunner seedRecruiters(CompanyRepository companyRepo, RecruiterProfileRepository recruiterRepo) {
        return args -> {
            if (companyRepo.count() > 0) return;

            Company techNova = new Company();
            techNova.setName("TechNova Maroc");
            techNova.setIndustry("Ingénierie Logicielle & Cloud");
            techNova.setWebsite("https://technova.example.com");
            techNova.setLocation("Casablanca");
            techNova.setDescription("Entreprise spécialisée dans les plateformes Cloud, microservices et IA.");
            techNova = companyRepo.save(techNova);

            Company atlas = new Company();
            atlas.setName("Atlas Digital");
            atlas.setIndustry("Transformation Digitale & FinTech");
            atlas.setWebsite("https://atlasdigital.example.com");
            atlas.setLocation("Rabat");
            atlas.setDescription("Cabinet de conseil et développement de solutions bancaires et RH.");
            atlas = companyRepo.save(atlas);

            RecruiterProfile r1 = new RecruiterProfile();
            r1.setFirstName("Karim");
            r1.setLastName("El Idrissi");
            r1.setEmail("karim@technova.example.com");
            r1.setPosition("Talent Acquisition Lead");
            r1.setCompany(techNova);
            recruiterRepo.save(r1);

            RecruiterProfile r2 = new RecruiterProfile();
            r2.setFirstName("Nadia");
            r2.setLastName("Berrada");
            r2.setEmail("nadia@atlasdigital.example.com");
            r2.setPosition("HR Business Partner");
            r2.setCompany(atlas);
            recruiterRepo.save(r2);
        };
    }
}
