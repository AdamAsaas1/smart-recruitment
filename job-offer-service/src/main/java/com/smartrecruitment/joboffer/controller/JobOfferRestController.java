package com.smartrecruitment.joboffer.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.entity.JobOfferDailyReport;
import com.smartrecruitment.joboffer.repository.JobOfferDailyReportRepository;
import com.smartrecruitment.joboffer.service.JobOfferService;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobOfferRestController {

    private final JobOfferService service;
    private final JobLauncher jobLauncher;
    private final Job expireJobOffersJob;
    private final JobOfferDailyReportRepository reportRepository;

    public JobOfferRestController(
            JobOfferService service,
            JobLauncher jobLauncher,
            Job expireJobOffersJob,
            JobOfferDailyReportRepository reportRepository
    ) {
        this.service = service;
        this.jobLauncher = jobLauncher;
        this.expireJobOffersJob = expireJobOffersJob;
        this.reportRepository = reportRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobOffer create(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @RequestBody JobOfferService.JobOfferInput input) {
        RoleChecker.requireRecruiter(role);
        return service.create(input);
    }

    @GetMapping
    public List<JobOffer> listAll() {
        return service.listAll();
    }

    @GetMapping("/{id}")
    public JobOffer getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/publish")
    public JobOffer publish(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id) {
        RoleChecker.requireRecruiter(role);
        return service.publish(id);
    }

    @PatchMapping("/{id}/close")
    public JobOffer close(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id) {
        RoleChecker.requireRecruiter(role);
        return service.close(id);
    }

    @PostMapping("/batch/expire")
    public Map<String, Object> triggerExpirationBatch(@RequestHeader(RoleChecker.ROLE_HEADER) String role) throws Exception {
        RoleChecker.requireRecruiter(role);
        JobExecution exec = jobLauncher.run(
                expireJobOffersJob,
                new JobParametersBuilder().addLong("timestamp", System.currentTimeMillis()).toJobParameters()
        );
        return Map.of("jobId", exec.getJobId(), "status", exec.getStatus().toString());
    }

    @GetMapping("/reports")
    public List<JobOfferDailyReport> getReports(@RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRecruiter(role);
        return reportRepository.findAll();
    }
}
