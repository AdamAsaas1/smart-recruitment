package com.smartrecruitment.recruiter.controller;

import com.smartrecruitment.recruiter.entity.RecruiterProfile;
import com.smartrecruitment.recruiter.repository.RecruiterProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/recruiters")
public class RecruiterController {

    private final RecruiterProfileRepository recruiterRepo;
    public RecruiterController(RecruiterProfileRepository recruiterRepo) {
        this.recruiterRepo = recruiterRepo;
    }

    @GetMapping
    public List<RecruiterProfile> listAll() {
        return recruiterRepo.findAll();
    }

    @GetMapping("/{id}")
    public RecruiterProfile getById(@PathVariable Long id) {
        return recruiterRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recruiter not found: " + id));
    }

    @GetMapping("/me")
    public RecruiterProfile getMe(@RequestHeader("X-User-Id") Long userId) {
        return recruiterRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recruiter profile not found"));
    }

    @GetMapping("/company/{companyId}")
    public List<RecruiterProfile> getByCompany(@PathVariable Long companyId) {
        return recruiterRepo.findByCompanyId(companyId);
    }
}
