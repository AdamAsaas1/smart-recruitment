package com.smartrecruitment.application.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "CANDIDATE-SERVICE")
public interface CandidateClient {

    @GetMapping("/internal/candidates/{id}")
    CandidateDto getCandidateById(@PathVariable("id") Long id);

    @PostMapping("/internal/cvs/{cvId}/submit")
    CvDto submitCv(@PathVariable("cvId") Long cvId, @RequestParam("candidateId") Long candidateId);

    @GetMapping("/internal/cvs/{cvId}/file")
    ResponseEntity<byte[]> getCvFile(@PathVariable("cvId") Long cvId);
}
