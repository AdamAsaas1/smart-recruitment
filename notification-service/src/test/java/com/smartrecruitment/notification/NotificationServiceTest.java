package com.smartrecruitment.notification;

import com.smartrecruitment.common.events.ApplicationStatusChangedEvent;
import com.smartrecruitment.common.events.ApplicationSubmittedEvent;
import com.smartrecruitment.common.events.InterviewScheduledEvent;
import com.smartrecruitment.notification.listener.RecruitmentEventListener;
import com.smartrecruitment.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:notif_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "app.security.enabled=false",
        "app.seed.enabled=false"
})
class NotificationServiceTest {

    @Autowired
    private RecruitmentEventListener listener;

    @Autowired
    private NotificationRepository repository;

    @Test
    void shouldPersistNotificationsFromEvents() {
        listener.onApplicationSubmitted(new ApplicationSubmittedEvent(
                1L, 10L, "Lead Java", 1L, 5L, "Amina", "amina@example.com", Instant.now()
        ));
        listener.onApplicationStatusChanged(new ApplicationStatusChangedEvent(
                1L, 10L, "Lead Java", 5L, "amina@example.com", "SUBMITTED", "SHORTLISTED", "Bravo", Instant.now()
        ));

        listener.onInterviewScheduled(new InterviewScheduledEvent(
                1L, 1L, 10L, 6L, "amina@example.com", 1L, Instant.parse("2026-12-30T09:00:00Z"), 30, "VIDEO", null
        ));
        assertThat(repository.findByRecipientIdOrderByCreatedAtDesc(6L).get(0).getMessage())
                .startsWith("Un entretien (visio) est planifié le 30/12/2026 à ");

        assertThat(repository.findByRecipientIdOrderByCreatedAtDesc(5L)).hasSize(2);
        assertThat(repository.countByRecipientIdAndReadFlagFalse(5L)).isEqualTo(2);
        assertThat(repository.findByCompanyIdOrderByCreatedAtDesc(1L)).singleElement()
                .satisfies(item -> {
                    assertThat(item.getRecipientId()).isNull();
                    assertThat(item.getMessage()).contains("Amina", "Lead Java");
                });
    }
}
