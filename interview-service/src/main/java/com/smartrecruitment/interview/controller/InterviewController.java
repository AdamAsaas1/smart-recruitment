package com.smartrecruitment.interview.controller;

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
    public Interview schedule(@Valid @RequestBody InterviewService.ScheduleInterviewRequest request) {
        return service.schedule(request);
    }

    @GetMapping
    public List<Interview> listAll() {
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
    public List<Interview> byRecruiter(@PathVariable Long recruiterId) {
        return service.byRecruiter(recruiterId);
    }

    @PatchMapping("/{id}/reschedule")
    public Interview reschedule(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.reschedule(id, Instant.parse(body.get("scheduledAt")));
    }

    @PatchMapping("/{id}/cancel")
    public Interview cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PatchMapping("/{id}/feedback")
    public Interview feedback(@PathVariable Long id, @RequestBody InterviewService.FeedbackRequest request) {
        return service.submitFeedback(id, request);
    }
}
