package com.smartrecruitment.candidate.repository;

import com.smartrecruitment.candidate.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    Optional<Candidate> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    boolean existsByEmail(String email);
}
