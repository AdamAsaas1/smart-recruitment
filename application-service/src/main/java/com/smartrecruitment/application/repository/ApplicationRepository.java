package com.smartrecruitment.application.repository;

import com.smartrecruitment.application.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByOfferIdInOrderByAppliedAtDesc(List<Long> offerIds);
    boolean existsByOfferIdAndCandidateId(Long offerId, Long candidateId);
    List<Application> findByCandidateIdOrderByAppliedAtDesc(Long candidateId);
    List<Application> findByCandidateUserIdOrderByAppliedAtDesc(Long candidateUserId);
    List<Application> findByOfferIdOrderByAppliedAtDesc(Long offerId);
}
