package com.smartrecruitment.interview.repository;

import com.smartrecruitment.interview.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByCandidateIdOrderByScheduledAtAsc(Long candidateId);
    List<Interview> findByRecruiterIdOrderByScheduledAtAsc(Long recruiterId);
    List<Interview> findByRecruiterIdAndStatusAndScheduledAtBetween(
            Long recruiterId,
            Interview.InterviewStatus status,
            Instant start,
            Instant end
    );
    List<Interview> findByStatusAndReminderSentFalseAndScheduledAtBetween(
            Interview.InterviewStatus status,
            Instant start,
            Instant end
    );
}
