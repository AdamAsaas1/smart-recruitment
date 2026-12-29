package com.smartrecruitment.interview.service;

import com.smartrecruitment.common.events.InterviewScheduledEvent;
import com.smartrecruitment.common.events.RabbitMQConstants;
import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.repository.InterviewRepository;
import jakarta.validation.constraints.NotNull;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public InterviewService(InterviewRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public record ScheduleInterviewRequest(
            @NotNull Long applicationId,
            @NotNull Long jobOfferId,
            @NotNull Long candidateId,
            String candidateEmail,
            @NotNull Long recruiterId,
            @NotNull Instant scheduledAt,
            Integer durationMinutes,
            Interview.InterviewMode mode,
            String meetingLinkOrLocation,
            String jobTitle,
            String companyName
    ) {}

    public record FeedbackRequest(String feedback, Integer score) {}

    private boolean active(Interview interview) {
        return interview.getStatus() == Interview.InterviewStatus.SCHEDULED
                || interview.getStatus() == Interview.InterviewStatus.RESCHEDULED;
    }

    private void checkSlot(Interview target, Instant start) {
        int duration = target.getDurationMinutes();
        if (start == null || !start.isAfter(Instant.now()) || duration < 15 || duration > 480) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Créneau invalide");
        }
        Instant end = start.plus(duration, ChronoUnit.MINUTES);
        for (Interview other : repository.findByRecruiterIdOrCandidateId(target.getRecruiterId(), target.getCandidateId())) {
            if (!active(other) || other.getId().equals(target.getId())) continue;
            Instant otherEnd = other.getScheduledAt().plus(other.getDurationMinutes(), ChronoUnit.MINUTES);
            if (other.getApplicationId().equals(target.getApplicationId()) || (other.getScheduledAt().isBefore(end) && start.isBefore(otherEnd))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Un entretien est déjà prévu");
            }
        }
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public Interview schedule(ScheduleInterviewRequest req) {
        int duration = req.durationMinutes() != null ? req.durationMinutes() : 45;
        String contact = req.meetingLinkOrLocation() == null ? "" : req.meetingLinkOrLocation().strip();
        var mode = req.mode() == null ? Interview.InterviewMode.VIDEO : req.mode();
        if (contact.isEmpty() || contact.length() > 255
                || (mode == Interview.InterviewMode.VIDEO && !contact.matches("https://[^/\\s]+(?:/\\S*)?"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lien ou lieu manquant ou invalide");
        }
        Interview interview = new Interview();
        interview.setJobTitle(req.jobTitle());
        interview.setCompanyName(req.companyName());
        interview.setApplicationId(req.applicationId());
        interview.setJobOfferId(req.jobOfferId());
        interview.setCandidateId(req.candidateId());
        interview.setCandidateEmail(req.candidateEmail());
        interview.setRecruiterId(req.recruiterId());
        interview.setScheduledAt(req.scheduledAt());
        interview.setDurationMinutes(duration);
        interview.setMode(mode);
        interview.setMeetingLinkOrLocation(contact);
        checkSlot(interview, req.scheduledAt());
        interview.setStatus(Interview.InterviewStatus.SCHEDULED);

        return saveAndNotify(interview);
    }

    private Interview saveAndNotify(Interview interview) {
        Interview saved = repository.saveAndFlush(interview);

        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_NAME,
                RabbitMQConstants.INTERVIEW_SCHEDULED_KEY,
                new InterviewScheduledEvent(
                        saved.getId(),
                        saved.getApplicationId(),
                        saved.getJobOfferId(),
                        saved.getCandidateId(),
                        saved.getCandidateEmail(),
                        saved.getRecruiterId(),
                        saved.getScheduledAt(),
                        saved.getDurationMinutes(),
                        saved.getMode().name(),
                        saved.getMeetingLinkOrLocation(), saved.getStatus().name(), saved.getJobTitle(), saved.getCompanyName()
                )
        );
        return saved;
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public Interview reschedule(Long id, Instant newScheduledAt) {
        Interview interview = getById(id);
        if (!active(interview)) throw new ResponseStatusException(HttpStatus.CONFLICT);
        checkSlot(interview, newScheduledAt);
        interview.setScheduledAt(newScheduledAt);
        interview.setStatus(Interview.InterviewStatus.RESCHEDULED);
        interview.setReminderSent(false);
        return saveAndNotify(interview);
    }

    @Transactional
    public Interview cancel(Long id) {
        Interview interview = getById(id);
        if (!active(interview)) throw new ResponseStatusException(HttpStatus.CONFLICT);
        interview.setStatus(Interview.InterviewStatus.CANCELLED);
        return saveAndNotify(interview);
    }

    @Transactional
    public Interview submitFeedback(Long id, FeedbackRequest req) {
        Interview interview = getById(id);
        interview.setFeedback(req.feedback());
        interview.setScore(req.score());
        interview.setStatus(Interview.InterviewStatus.COMPLETED);
        return repository.save(interview);
    }

    public Interview getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview not found: " + id));
    }

    public List<Interview> listAll() {
        return repository.findAll();
    }

    public List<Interview> byCandidate(Long candidateId) {
        return repository.findByCandidateIdOrderByScheduledAtAsc(candidateId);
    }

    public List<Interview> byRecruiter(Long recruiterId) {
        return repository.findByRecruiterIdOrderByScheduledAtAsc(recruiterId);
    }
}
