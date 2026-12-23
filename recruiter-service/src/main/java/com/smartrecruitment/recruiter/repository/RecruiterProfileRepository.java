package com.smartrecruitment.recruiter.repository;

import com.smartrecruitment.recruiter.entity.RecruiterProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecruiterProfileRepository extends JpaRepository<RecruiterProfile, Long> {
    Optional<RecruiterProfile> findByKeycloakId(String keycloakId);
    List<RecruiterProfile> findByCompanyId(Long companyId);
}
