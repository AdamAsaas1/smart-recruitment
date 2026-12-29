package com.smartrecruitment.notification.listener;

import com.smartrecruitment.common.events.*;
import com.smartrecruitment.notification.entity.Notification;
import com.smartrecruitment.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Component
public class RecruitmentEventListener {

    private static final Logger log = LoggerFactory.getLogger(RecruitmentEventListener.class);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").withZone(ZoneId.of("Africa/Casablanca"));
    private static final Map<String, String> LABELS = Map.of(
            "SUBMITTED", "Envoyée", "IN_REVIEW", "En cours d'étude", "INTERVIEW", "Entretien",
            "ACCEPTED", "Acceptée", "REJECTED", "Refusée",
            "VIDEO", "visio", "ONSITE", "sur site", "PHONE", "téléphone");
    private final NotificationRepository repository;

    private final AcceptanceMail mail;

    public RecruitmentEventListener(NotificationRepository repository, AcceptanceMail mail) {
        this.mail = mail;
        this.repository = repository;
    }

    @org.springframework.transaction.annotation.Transactional
    @RabbitListener(queues = RabbitMQConstants.APPLICATION_SUBMITTED_QUEUE)
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        log.info("Received ApplicationSubmittedEvent for applicationId={}", event.applicationId());
        Notification notif = new Notification();
        notif.setRecipientId(event.candidateId());
        notif.setRecipientEmail(event.candidateEmail());
        notif.setType("APPLICATION_SUBMITTED");
        notif.setApplicationId(event.applicationId());
        notif.setTitle("Candidature envoyée");
        notif.setMessage("Votre candidature pour le poste '" + event.jobTitle() + "' a bien été enregistrée.");
        repository.save(notif);
        if (event.companyId() != null) {
            Notification received = new Notification();
            received.setCompanyId(event.companyId());
            received.setApplicationId(event.applicationId());
            received.setType("APPLICATION_RECEIVED");
            received.setTitle("Nouvelle candidature");
            received.setMessage(event.candidateName() + " a postulé au poste « " + event.jobTitle() + " ».");
            repository.save(received);
        }
    }

    @RabbitListener(queues = RabbitMQConstants.APPLICATION_STATUS_QUEUE)
    @org.springframework.transaction.annotation.Transactional
    public void onApplicationStatusChanged(ApplicationStatusChangedEvent event) {
        log.info("Received ApplicationStatusChangedEvent for applicationId={} -> {}", event.applicationId(), event.newStatus());
        Notification notif = new Notification();
        notif.setRecipientId(event.candidateId());
        notif.setRecipientEmail(event.candidateEmail());
        notif.setType("STATUS_CHANGED");
        if ("ACCEPTED".equals(event.newStatus()) && !"ACCEPTED".equals(event.oldStatus())) {
            mail.enqueue(event);
        }
        notif.setApplicationId(event.applicationId());
        notif.setTitle("Mise à jour de candidature");
        notif.setMessage("Votre candidature pour '" + event.jobTitle() + "' est passée au statut : " + label(event.newStatus())
                + (event.comment() != null ? " (" + event.comment() + ")" : ""));
        repository.save(notif);
    }

    @RabbitListener(queues = RabbitMQConstants.INTERVIEW_SCHEDULED_QUEUE)
    @org.springframework.transaction.annotation.Transactional
    public void onInterviewScheduled(InterviewScheduledEvent event) {
        log.info("Received InterviewScheduledEvent for interviewId={}", event.interviewId());
        Notification notif = new Notification();
        notif.setRecipientId(event.candidateId());
        notif.setRecipientEmail(event.candidateEmail());
        String status = event.status() == null ? "SCHEDULED" : event.status();
        String action = switch (status) {
            case "CANCELLED" -> "annulé";
            case "RESCHEDULED" -> "déplacé";
            default -> "planifié";
        };
        notif.setType("INTERVIEW_" + status);
        notif.setApplicationId(event.applicationId());
        notif.setTitle("Entretien " + action + (event.jobTitle() == null ? "" : " · " + event.jobTitle()));
        String details = "Un entretien (" + label(event.mode()) + ") est " + action + " le "
                + date(event.scheduledAt()) + " (Casablanca) · " + event.durationMinutes() + " min";
        if (event.companyName() != null) details += " · " + event.companyName();
        if (!"CANCELLED".equals(status) && event.meetingLinkOrLocation() != null) details += " — " + event.meetingLinkOrLocation();
        notif.setMessage(details);
        mail.invite(event, notif.getTitle(), details);
        repository.save(notif);
    }

    @RabbitListener(queues = RabbitMQConstants.INTERVIEW_REMINDER_QUEUE)
    public void onInterviewReminder(InterviewReminderEvent event) {
        log.info("Received InterviewReminderEvent for interviewId={}", event.interviewId());
        Notification notif = new Notification();
        notif.setRecipientId(event.candidateId());
        notif.setRecipientEmail(event.candidateEmail());
        notif.setType("INTERVIEW_REMINDER");
        notif.setTitle("Rappel d'entretien (24h)");
        notif.setMessage("Rappel : votre entretien (" + label(event.mode()) + ") aura lieu le " + date(event.scheduledAt()));
        repository.save(notif);
    }

    private static String label(String code) {
        return code == null ? "" : LABELS.getOrDefault(code, code);
    }

    private static String date(Instant instant) {
        return instant == null ? "" : DATE.format(instant);
    }
}
