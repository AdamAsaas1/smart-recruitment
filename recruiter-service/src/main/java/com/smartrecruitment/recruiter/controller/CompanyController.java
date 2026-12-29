package com.smartrecruitment.recruiter.controller;

import com.smartrecruitment.recruiter.entity.Company;
import com.smartrecruitment.recruiter.repository.CompanyRepository;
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

    @GetMapping
    public List<Company> listAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Company getById(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found: " + id));
    }

}
