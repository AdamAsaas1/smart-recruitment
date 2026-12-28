package com.smartrecruitment.candidate.repository;

import com.smartrecruitment.candidate.entity.CvDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CvDocumentRepository extends JpaRepository<CvDocument, Long> {
    List<CvDocument> findByCandidateIdAndHiddenFalseOrderByUploadedAtDesc(Long candidateId);
    Optional<CvDocument> findByIdAndCandidateIdAndHiddenFalse(Long id, Long candidateId);
}
