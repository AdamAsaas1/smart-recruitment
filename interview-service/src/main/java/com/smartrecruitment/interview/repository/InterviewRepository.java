package com.smartrecruitment.interview.repository;

import com.smartrecruitment.interview.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByCandidateIdOrderByScheduledAtAsc(Long candidateId);
    List<Interview> findByRecruiterIdOrderByScheduledAtAsc(Long recruiterId);
    List<Interview> findByRecruiterIdOrCandidateId(Long recruiterId, Long candidateId);
    List<Interview> findByStatusInAndReminderSentFalseAndScheduledAtBetween(
            List<Interview.InterviewStatus> statuses,
            Instant start,
            Instant end
    );
}
