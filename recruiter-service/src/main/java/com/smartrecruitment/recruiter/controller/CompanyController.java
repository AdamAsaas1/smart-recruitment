package com.smartrecruitment.recruiter.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.recruiter.entity.Company;
import com.smartrecruitment.recruiter.repository.CompanyRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyRepository repository;

    public CompanyController(CompanyRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Company create(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @Valid @RequestBody Company company) {
        RoleChecker.requireRecruiter(role);
        return repository.save(company);
    }

    @GetMapping
    public List<Company> listAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Company getById(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found: " + id));
    }

    @PutMapping("/{id}")
    public Company update(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id, @Valid @RequestBody Company updated) {
        RoleChecker.requireRecruiter(role);
        Company existing = getById(id);
        existing.setName(updated.getName());
        existing.setIndustry(updated.getIndustry());
        existing.setWebsite(updated.getWebsite());
        existing.setLocation(updated.getLocation());
        existing.setDescription(updated.getDescription());
        return repository.save(existing);
    }
}
