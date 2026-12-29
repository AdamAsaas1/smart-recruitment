package com.smartrecruitment.joboffer.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import com.smartrecruitment.joboffer.service.OfferAccess;
import com.smartrecruitment.joboffer.service.JobOfferService.JobOfferInput;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/jobs/linkedin")
public class LinkedinController {
    private final OfferAccess access;
    private final JobOfferRepository repository;
    private final RestClient agent;

    public LinkedinController(OfferAccess access, JobOfferRepository repository,
                              @Value("${app.agent.url:http://localhost:8000}") String url) {
        this.access = access;
        this.repository = repository;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(35000);
        agent = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public record Source(String linkedinId, String linkedinUrl, String companyName, String title,
                         String location, String description, String skills, String qualifications,
                         String datePosted, String validThrough, String employmentType,
                         String contractType, String remoteMode) {}
    public record Preview(Source source, UUID token, Long existingId) {}
    private record Pending(Long userId, Source source, Instant until) {}
    private final Map<UUID, Pending> pending = new LinkedHashMap<>();

    private synchronized UUID remember(Long userId, Source source) {
        pending.values().removeIf(item -> item.until().isBefore(Instant.now()) || item.userId().equals(userId));
        if (pending.size() >= 500) pending.remove(pending.keySet().iterator().next());
        UUID token = UUID.randomUUID();
        pending.put(token, new Pending(userId, source, Instant.now().plusSeconds(1800)));
        return token;
    }

    private synchronized Source source(Long userId, UUID token) {
        Pending item = pending.get(token);
        if (item == null || !item.userId().equals(userId) || item.until().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Aperçu expiré");
        }
        return item.source();
    }

    @GetMapping("/company")
    public List<JobOffer> companyOffers(@RequestHeader("X-User-Id") Long userId,
                                        @RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRole(role, "RECRUITER");
        return repository.findByCompanyIdOrderByCreatedAtDesc(access.recruiter(userId).company().id());
    }

    @PostMapping("/extract")
    public Preview extract(@RequestHeader("X-User-Id") Long userId,
                           @RequestHeader(RoleChecker.ROLE_HEADER) String role,
                           @RequestParam(required = false) MultipartFile file,
                           @RequestParam(defaultValue = "") String text) {
        RoleChecker.requireRole(role, "CANDIDATE", "RECRUITER");
        if (text.length() > 20000) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        var form = new LinkedMultiValueMap<String, Object>();
        if (file != null) form.add("file", file.getResource());
        form.add("text", text);
        try {
            Source data = agent.post().uri("/offer-import").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form).retrieve().body(Source.class);
            if (data == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            if ("CANDIDATE".equals(role)) return new Preview(data, null, null);
            if (data.linkedinId() != null) {
                Long company = access.recruiter(userId).company().id();
                var existing = repository.findByCompanyIdAndLinkedinId(company, data.linkedinId());
                if (existing.isPresent()) return new Preview(null, null, existing.get().getId());
            }
            return new Preview(data, remember(userId, data), null);
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(ex.getStatusCode());
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
    }

    public record Result(JobOffer offer, boolean duplicate) {}

    @PostMapping("/{token}/draft")
    public Result draft(@RequestHeader("X-User-Id") Long userId,
                        @RequestHeader(RoleChecker.ROLE_HEADER) String role,
                        @PathVariable UUID token, @RequestBody JobOfferInput input) {
        RoleChecker.requireRole(role, "RECRUITER");
        Source data = source(userId, token);
        var owned = access.withOwner(userId, role, input);
        if (input.title() == null || input.title().length() > 255 || input.description() == null
                || input.description().length() > 4000 || (input.location() != null && input.location().length() > 255)
                || input.requiredSkills() == null || input.requiredSkills().stream().anyMatch(s -> s == null || s.length() > 255)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        JobOffer offer = new JobOffer();
        offer.setCompanyId(owned.companyId());
        offer.setCompanyName(owned.companyName());
        offer.setRecruiterId(owned.recruiterId());
        offer.setTitle(input.title().strip());
        offer.setDescription(input.description().strip());
        offer.setLocation(input.location());
        offer.setRequiredSkills(new ArrayList<>(input.requiredSkills()));
        offer.setContractType(input.contractType());
        offer.setRemoteMode(input.remoteMode());
        offer.attachSource(data.linkedinId(), data.companyName(), data.datePosted());
        try {
            if (input.expiresAt() != null && !input.expiresAt().isBlank()) {
                offer.setExpiresAt(Instant.parse(input.expiresAt()));
            }
        } catch (java.time.DateTimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return new Result(repository.saveAndFlush(offer), false);
        } catch (DataIntegrityViolationException ex) {
            if (data.linkedinId() == null) throw ex;
            return repository.findByCompanyIdAndLinkedinId(owned.companyId(), data.linkedinId())
                    .map(existing -> new Result(existing, true)).orElseThrow(() -> ex);
        }
    }

    @PatchMapping("/{id}/confirm")
    public JobOffer confirm(@RequestHeader("X-User-Id") Long userId,
                            @RequestHeader(RoleChecker.ROLE_HEADER) String role, @PathVariable Long id,
                            @RequestBody String company) {
        access.requireOwner(userId, role, id);
        JobOffer offer = repository.findById(id).orElseThrow();
        if (!offer.isImported() || !offer.getCompanyName().equals(company.strip())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        offer.confirmCompany();
        return repository.save(offer);
    }
}
