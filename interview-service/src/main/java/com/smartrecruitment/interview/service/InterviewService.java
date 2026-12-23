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
            String meetingLinkOrLocation
    ) {}

    public record FeedbackRequest(String feedback, Integer score) {}

    @Transactional
    public Interview schedule(ScheduleInterviewRequest req) {
        int duration = req.durationMinutes() != null ? req.durationMinutes() : 45;
        Instant windowStart = req.scheduledAt().minus(duration, ChronoUnit.MINUTES);
        Instant windowEnd = req.scheduledAt().plus(duration, ChronoUnit.MINUTES);

        List<Interview> conflicts = repository.findByRecruiterIdAndStatusAndScheduledAtBetween(
                req.recruiterId(),
                Interview.InterviewStatus.SCHEDULED,
                windowStart,
                windowEnd
        );
        if (!conflicts.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Recruiter already has an interview scheduled in this time slot");
        }

        Interview interview = new Interview();
        interview.setApplicationId(req.applicationId());
        interview.setJobOfferId(req.jobOfferId());
        interview.setCandidateId(req.candidateId());
        interview.setCandidateEmail(req.candidateEmail());
        interview.setRecruiterId(req.recruiterId());
        interview.setScheduledAt(req.scheduledAt());
        interview.setDurationMinutes(duration);
        interview.setMode(req.mode() != null ? req.mode() : Interview.InterviewMode.VIDEO);
        interview.setMeetingLinkOrLocation(req.meetingLinkOrLocation());
        interview.setStatus(Interview.InterviewStatus.SCHEDULED);

        Interview saved = repository.save(interview);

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
                        saved.getMeetingLinkOrLocation()
                )
        );
        return saved;
    }

    @Transactional
    public Interview reschedule(Long id, Instant newScheduledAt) {
        Interview interview = getById(id);
        interview.setScheduledAt(newScheduledAt);
        interview.setStatus(Interview.InterviewStatus.RESCHEDULED);
        interview.setReminderSent(false);
        return repository.save(interview);
    }

    @Transactional
    public Interview cancel(Long id) {
        Interview interview = getById(id);
        interview.setStatus(Interview.InterviewStatus.CANCELLED);
        return repository.save(interview);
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
