package com.smartrecruitment.joboffer.repository;

import com.smartrecruitment.joboffer.entity.JobOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;

public interface JobOfferRepository extends JpaRepository<JobOffer, Long>, JpaSpecificationExecutor<JobOffer> {
    List<JobOffer> findByStatusAndExpiresAtBefore(JobOffer.JobOfferStatus status, Instant cutoff);
    List<JobOffer> findByCompanyIdOrderByCreatedAtDesc(Long companyId);
    java.util.Optional<JobOffer> findByCompanyIdAndLinkedinId(Long companyId, String linkedinId);
    long countByStatus(JobOffer.JobOfferStatus status);
}
