package com.smartrecruitment.notification.listener;

import com.smartrecruitment.common.events.ApplicationStatusChangedEvent;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AcceptanceMail {
    private final JdbcTemplate db;
    private final JavaMailSender sender;
    private final String from;

    public AcceptanceMail(JdbcTemplate db, org.springframework.beans.factory.ObjectProvider<JavaMailSender> sender, @Value("${app.mail.from:recrutement@example.test}") String from) {
        this.db = db;
        this.sender = sender.getIfAvailable();
        this.from = from;
        db.execute("""
            create table if not exists acceptance_mail (
                event_key varchar(120) primary key, recipient varchar(320), title text,
                attempts integer default 0, due timestamp default current_timestamp, sent boolean default false
            )
            """);
        db.execute("alter table acceptance_mail add column if not exists subject varchar(255)");
        db.execute("alter table acceptance_mail add column if not exists body text");
    }

    public void invite(com.smartrecruitment.common.events.InterviewScheduledEvent event, String title, String details) {
        String email = event.candidateEmail();
        if (email == null || email.isBlank()) return;
        String key = "interview/" + event.interviewId() + "/" + event.status() + "/" + event.scheduledAt();
        String subject = "Convocation à un entretien";
        if ("RESCHEDULED".equals(event.status()) || "CANCELLED".equals(event.status())) {
            subject = title;
        }
        String body = "Bonjour,\n\n" + title + "\n" + details
                + "\n\nConsultez la rubrique Mes candidatures pour suivre votre dossier.\n\nL’équipe recrutement";
        db.update("insert into acceptance_mail(event_key, recipient, subject, body) values (?, ?, ?, ?) on conflict do nothing",
                key, email, subject.replaceAll("[\\r\\n]", " "), body);
    }

    public void enqueue(ApplicationStatusChangedEvent event) {
        if (event.candidateEmail() == null || event.candidateEmail().isBlank()) return;
        db.update("insert into acceptance_mail(event_key, recipient, title) values (?, ?, ?) on conflict do nothing",
                event.applicationId() + "/" + event.changedAt(), event.candidateEmail(), event.jobTitle());
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void deliver() {
        if (sender == null) return;
        db.query("""
            select event_key, recipient, title, subject, body from acceptance_mail
            where sent=false and attempts < 5 and due <= current_timestamp
            order by due limit 1 for update skip locked
            """, (org.springframework.jdbc.core.RowCallbackHandler) row -> {
            String key = row.getString("event_key");
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(row.getString("recipient"));
            if (row.getString("subject") != null) {
                message.setSubject(row.getString("subject"));
                message.setText(row.getString("body"));
            } else {
            message.setSubject("Votre candidature a été acceptée");
            message.setText("Bonjour,\n\nVotre candidature au poste « " + row.getString("title")
                    + " » a été acceptée. Retrouvez le suivi dans la rubrique Mes candidatures de Smart Recruitment.\n\nL’équipe recrutement");
            }
            try {
                sender.send(message);
                db.update("update acceptance_mail set sent=true, recipient=null, title=null, subject=null, body=null where event_key=?", key);
            } catch (MailException ex) {
                LoggerFactory.getLogger(AcceptanceMail.class).warn("Échec SMTP pour {}", key);
                db.update("update acceptance_mail set attempts=attempts+1, due=? where event_key=?",
                        java.sql.Timestamp.from(java.time.Instant.now().plusSeconds(60)), key);
            }
        });
    }
}
