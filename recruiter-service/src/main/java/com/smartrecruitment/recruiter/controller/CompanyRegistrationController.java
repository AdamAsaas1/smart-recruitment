package com.smartrecruitment.recruiter.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.recruiter.entity.Company;
import com.smartrecruitment.recruiter.entity.CompanyDocuments;
import com.smartrecruitment.recruiter.entity.RecruiterProfile;
import com.smartrecruitment.recruiter.repository.CompanyDocumentsRepository;
import com.smartrecruitment.recruiter.repository.CompanyRepository;
import com.smartrecruitment.recruiter.repository.RecruiterProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.io.*;
import java.util.*;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/companies")
public class CompanyRegistrationController {
    private final CompanyProofChecker checker;
    private final CompanyRepository companies;
    private final RecruiterProfileRepository recruiters;
    private final CompanyDocumentsRepository documents;

    public CompanyRegistrationController(CompanyRepository companies, RecruiterProfileRepository recruiters,
                                         CompanyDocumentsRepository documents, CompanyProofChecker checker) {
        this.checker = checker;
        this.companies = companies;
        this.recruiters = recruiters;
        this.documents = documents;
    }

    public record Submission(@NotBlank @Size(max=100) String firstName, @NotBlank @Size(max=100) String lastName,
                             @NotBlank @Size(max=150) String position, @NotBlank @Size(max=180) String name,
                             @NotBlank @Size(max=150) String industry, @NotBlank @Size(max=150) String location,
                             @NotBlank @Size(max=80) String country,
                             @NotBlank @Pattern(regexp="[A-Za-z0-9 ./-]{3,60}") String registration,
                             @NotNull @Size(max=250) @Pattern(regexp="|https://[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/\\S*)?") String website,
                             @NotBlank @Size(max=2000) String description, @AssertTrue boolean authorized) {}

    private byte[] pdf(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        byte[] data = file.getBytes();
        if (data.length < 8 || !Arrays.equals(Arrays.copyOf(data, 5), "%PDF-".getBytes())) {
            throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
        }
        return data;
    }

    private byte[] logo(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > 1024 * 1024) throw new ResponseStatusException(PAYLOAD_TOO_LARGE);
        try (var input = ImageIO.createImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
            var reader = readers.next();
            try {
                reader.setInput(input);
                if (!Set.of("PNG", "JPEG").contains(reader.getFormatName().toUpperCase(Locale.ROOT))
                        || reader.getWidth(0) > 2000 || reader.getHeight(0) > 2000) {
                    throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
                }
                var out = new ByteArrayOutputStream();
                ImageIO.write(reader.read(0), "png", out);
                return out.toByteArray();
            } finally {
                reader.dispose();
            }
        }
    }

    @PostMapping("/registration")
    @Transactional(rollbackFor = Exception.class)
    public RecruiterProfile register(@RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Email") String email, @RequestHeader(RoleChecker.ROLE_HEADER) String role,
            @Valid @RequestPart Submission details, @RequestPart MultipartFile proof,
            @RequestPart(required=false) MultipartFile logo, @RequestPart(required=false) MultipartFile brochure) throws IOException {
        RoleChecker.requireRole(role, "RECRUITER");
        RecruiterProfile profile = recruiters.findByUserId(userId).orElseGet(RecruiterProfile::new);
        Company company = profile.getCompany();
        if (company != null) throw new ResponseStatusException(CONFLICT);
        company = new Company();
        String name = details.name().strip().replaceAll("\\s+", " ");
        if (companies.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(CONFLICT);
        }
        String number = details.registration().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (number.length() < 3 || number.chars().noneMatch(Character::isDigit) || proof.isEmpty()) throw new ResponseStatusException(BAD_REQUEST);
        byte[] evidence = pdf(proof);
        byte[] picture = logo(logo);
        byte[] presentation = pdf(brochure);
        if (Arrays.equals(evidence, presentation)) throw new ResponseStatusException(BAD_REQUEST);
        if (!details.website().isBlank()) {
            String host;
            try {
                host = java.net.URI.create(details.website()).getHost();
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(BAD_REQUEST);
            }
            String domain = email.substring(email.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
            if (host == null || !host.toLowerCase(Locale.ROOT).replaceFirst("^www[.]", "").equals(domain)) {
                throw new ResponseStatusException(PRECONDITION_FAILED);
            }
        }
        checker.check(proof, name, number);
        company.setName(name);
        company.setIndustry(details.industry().strip());
        company.setLocation(details.location().strip());
        company.setDescription(details.description().strip());
        company.setWebsite(details.website());
        company.submit(details.country().strip(), number, picture != null, presentation != null);
        try {
            company = companies.saveAndFlush(company);
            Long id = company.getId();
            if (presentation != null || picture != null) {
                documents.save(new CompanyDocuments(id, presentation, picture));
            }
            profile.setCompany(company);
            profile.setUserId(userId);
            profile.setEmail(email);
            profile.setFirstName(details.firstName().strip());
            profile.setLastName(details.lastName().strip());
            profile.setPosition(details.position().strip());
            return recruiters.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(CONFLICT, "Entreprise ou représentant déjà enregistré");
        }
    }

    @GetMapping("/{id}/{kind:logo|brochure}")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @PathVariable String kind) {
        var files = documents.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        boolean image = kind.endsWith("logo");
        byte[] content = image ? files.getLogo() : files.getBrochure();
        if (content == null) throw new ResponseStatusException(NOT_FOUND);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", image ? "inline" : "attachment; filename=" + kind + ".pdf")
                .contentType(image ? MediaType.IMAGE_PNG : MediaType.APPLICATION_PDF).body(content);
    }
}
