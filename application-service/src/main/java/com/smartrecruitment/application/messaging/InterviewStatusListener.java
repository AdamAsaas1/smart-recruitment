package com.smartrecruitment.application.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smartrecruitment.application.entity.ApplicationStatus;
import com.smartrecruitment.application.repository.ApplicationRepository;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InterviewStatusListener {
    private final ApplicationRepository applications;

    public InterviewStatusListener(ApplicationRepository applications) {
        this.applications = applications;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Change(Long applicationId, Long candidateId, Long jobOfferId, String status) {}

    @Transactional
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "application.interview.status", durable = "true"),
            exchange = @Exchange(value = RabbitMQConfig.EXCHANGE_NAME, type = "topic"),
            key = "interview.scheduled"))
    public void update(Change event) {
        applications.findById(event.applicationId()).ifPresent(application -> {
            if (!application.getCandidateId().equals(event.candidateId()) || !application.getOfferId().equals(event.jobOfferId())) return;
            var current = application.getStatus();
            if ("CANCELLED".equals(event.status())) {
                if (current == ApplicationStatus.INTERVIEW) application.setStatus(ApplicationStatus.IN_REVIEW);
            } else if (current == ApplicationStatus.SUBMITTED || current == ApplicationStatus.IN_REVIEW) {
                application.setStatus(ApplicationStatus.INTERVIEW);
            }
        });
    }
}
