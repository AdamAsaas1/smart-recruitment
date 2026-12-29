package com.smartrecruitment.interview.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.service.InterviewAccess;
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
    private final InterviewAccess access;

    public InterviewController(InterviewService service, InterviewAccess access) {
        this.service = service;
        this.access = access;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Interview schedule(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @Valid @RequestBody InterviewService.ScheduleInterviewRequest request) {
        return service.schedule(access.verified(userId, role, request));
    }

    @GetMapping
    public List<Interview> listAll(@RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRole(role, "ADMIN");
        return service.listAll();
    }

    @GetMapping("/{id}")
    public Interview getById(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id) {
        Interview interview = service.getById(id);
        access.requireParticipant(userId, role, interview);
        return interview;
    }

    @GetMapping("/candidate/{candidateId}")
    public List<Interview> byCandidate(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long candidateId) {
        access.requireCandidate(userId, role, candidateId);
        return service.byCandidate(candidateId);
    }

    @GetMapping("/recruiter/{recruiterId}")
    public List<Interview> byRecruiter(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long recruiterId) {
        access.requireRecruiter(userId, role, recruiterId);
        return service.byRecruiter(recruiterId);
    }

    @PatchMapping("/{id}/reschedule")
    public Interview reschedule(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id, @RequestBody Map<String, String> body) {
        access.requireRecruiter(userId, role, service.getById(id).getRecruiterId());
        return service.reschedule(id, Instant.parse(body.get("scheduledAt")));
    }

    @PatchMapping("/{id}/cancel")
    public Interview cancel(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id) {
        access.requireRecruiter(userId, role, service.getById(id).getRecruiterId());
        return service.cancel(id);
    }

    @PatchMapping("/{id}/feedback")
    public Interview feedback(@RequestHeader("X-User-Id") Long userId, @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id, @RequestBody InterviewService.FeedbackRequest request) {
        access.requireRecruiter(userId, role, service.getById(id).getRecruiterId());
        return service.submitFeedback(id, request);
    }
}
