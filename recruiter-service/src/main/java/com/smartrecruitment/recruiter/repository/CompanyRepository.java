package com.smartrecruitment.recruiter.repository;

import com.smartrecruitment.recruiter.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    boolean existsByNameIgnoreCase(String name);
}
