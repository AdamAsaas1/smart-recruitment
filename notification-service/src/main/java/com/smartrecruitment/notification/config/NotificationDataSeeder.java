package com.smartrecruitment.notification.config;

import com.smartrecruitment.notification.entity.Notification;
import com.smartrecruitment.notification.repository.NotificationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class NotificationDataSeeder {

    @Bean
    CommandLineRunner seedNotifications(NotificationRepository repository) {
        return args -> {
            if (repository.count() > 0) return;

            Notification n1 = new Notification();
            n1.setRecipientId(1L);
            n1.setRecipientEmail("amina.benali@example.com");
            n1.setType("INTERVIEW_SCHEDULED");
            n1.setTitle("Entretien planifié");
            n1.setMessage("Un entretien (VIDEO) est planifié avec TechNova Maroc — https://meet.jit.si/smartrecruitment-1");
            n1.setReadFlag(false);

            Notification n2 = new Notification();
            n2.setRecipientId(2L);
            n2.setRecipientEmail("youssef.elamrani@example.com");
            n2.setType("STATUS_CHANGED");
            n2.setTitle("Mise à jour de candidature");
            n2.setMessage("Votre candidature pour 'Architecte API & GraphQL' est passée au statut : SHORTLISTED");
            n2.setReadFlag(false);

            Notification n3 = new Notification();
            n3.setRecipientId(1L);
            n3.setRecipientEmail("amina.benali@example.com");
            n3.setType("APPLICATION_SUBMITTED");
            n3.setTitle("Candidature envoyée");
            n3.setMessage("Votre candidature pour le poste 'Ingénieur Data & Spring Batch' a bien été enregistrée.");
            n3.setReadFlag(true);

            repository.saveAll(List.of(n1, n2, n3));
        };
    }
}
