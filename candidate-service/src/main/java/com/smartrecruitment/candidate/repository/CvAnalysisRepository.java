package com.smartrecruitment.candidate.repository;

import com.smartrecruitment.candidate.entity.CvAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CvAnalysisRepository extends JpaRepository<CvAnalysis, Long> {
    List<CvAnalysis> findByCandidateIdAndOfferIdOrderByCreatedAtDesc(Long candidateId, Long offerId);
    Optional<CvAnalysis> findByIdAndCandidateId(Long id, Long candidateId);
    List<CvAnalysis> findByCvId(Long cvId);
}
