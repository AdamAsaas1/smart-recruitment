package com.smartrecruitment.recruiter.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.recruiter.entity.Company;
import com.smartrecruitment.recruiter.entity.RecruiterProfile;
import com.smartrecruitment.recruiter.repository.CompanyRepository;
import com.smartrecruitment.recruiter.repository.RecruiterProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/recruiters")
public class RecruiterController {

    private final RecruiterProfileRepository recruiterRepo;
    private final CompanyRepository companyRepo;

    public RecruiterController(RecruiterProfileRepository recruiterRepo, CompanyRepository companyRepo) {
        this.recruiterRepo = recruiterRepo;
        this.companyRepo = companyRepo;
    }

    public record RecruiterRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @Email @NotBlank String email,
            String position,
            Long companyId
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecruiterProfile create(@RequestHeader("X-User-Id") Long userId,
                                   @RequestHeader(RoleChecker.ROLE_HEADER) String role,
                                   @Valid @RequestBody RecruiterRequest req) {
        RoleChecker.requireRecruiter(role);
        RecruiterProfile profile = new RecruiterProfile();
        profile.setUserId(userId);
        profile.setFirstName(req.firstName());
        profile.setLastName(req.lastName());
        profile.setEmail(req.email());
        profile.setPosition(req.position());
        if (req.companyId() != null) {
            Company company = companyRepo.findById(req.companyId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found: " + req.companyId()));
            profile.setCompany(company);
        }
        return recruiterRepo.save(profile);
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
