package com.smartrecruitment.interview.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.service.InterviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService service;

    public InterviewController(InterviewService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Interview schedule(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @Valid @RequestBody InterviewService.ScheduleInterviewRequest request) {
        RoleChecker.requireRecruiter(role);
        return service.schedule(request);
    }

    @GetMapping
    public List<Interview> listAll(@RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRecruiter(role);
        return service.listAll();
    }

    @GetMapping("/{id}")
    public Interview getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/candidate/{candidateId}")
    public List<Interview> byCandidate(@PathVariable Long candidateId) {
        return service.byCandidate(candidateId);
    }

    @GetMapping("/recruiter/{recruiterId}")
    public List<Interview> byRecruiter(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long recruiterId) {
        RoleChecker.requireRecruiter(role);
        return service.byRecruiter(recruiterId);
    }

    @PatchMapping("/{id}/reschedule")
    public Interview reschedule(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id, @RequestBody Map<String, String> body) {
        RoleChecker.requireRecruiter(role);
        return service.reschedule(id, Instant.parse(body.get("scheduledAt")));
    }

    @PatchMapping("/{id}/cancel")
    public Interview cancel(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id) {
        RoleChecker.requireRecruiter(role);
        return service.cancel(id);
    }

    @PatchMapping("/{id}/feedback")
    public Interview feedback(@RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id, @RequestBody InterviewService.FeedbackRequest request) {
        RoleChecker.requireRecruiter(role);
        return service.submitFeedback(id, request);
    }
}
