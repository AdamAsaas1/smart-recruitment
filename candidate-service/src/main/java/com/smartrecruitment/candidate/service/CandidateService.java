package com.smartrecruitment.candidate.service;

import com.smartrecruitment.candidate.dto.CandidateDto;
import com.smartrecruitment.candidate.dto.CreateCandidateRequest;
import com.smartrecruitment.candidate.dto.UpdateCandidateRequest;
import com.smartrecruitment.candidate.entity.Candidate;
import com.smartrecruitment.candidate.mapper.CandidateMapper;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final CandidateMapper candidateMapper;
    private final Path uploadDir;

    public CandidateService(CandidateRepository candidateRepository,
                            CandidateMapper candidateMapper,
                            @Value("${app.cv.upload-dir:uploads/cv}") String uploadDir) {
        this.candidateRepository = candidateRepository;
        this.candidateMapper = candidateMapper;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public CandidateDto createCandidate(Long userId, CreateCandidateRequest request) {
        if (candidateRepository.existsByUserId(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profil candidat déjà existant pour cet utilisateur");
        }
        if (candidateRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }

        Candidate candidate = new Candidate();
        candidate.setUserId(userId);
        candidate.setFirstName(request.firstName());
        candidate.setLastName(request.lastName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setCity(request.city());
        candidate.setSkills(request.skills());

        return candidateMapper.toDto(candidateRepository.save(candidate));
    }

    public CandidateDto getCandidateById(Long id) {
        Candidate candidate = findByIdOrThrow(id);
        return candidateMapper.toDto(candidate);
    }

    public void requireOwner(Long id, Long userId, String role) {
        ensureOwnerOrAdmin(findByIdOrThrow(id), userId, role);
    }

    public CandidateDto getCandidateByUserId(Long userId) {
        return candidateRepository.findByUserId(userId)
                .map(candidateMapper::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil candidat non créé"));
    }

    public CandidateDto updateCandidate(Long id, Long userId, String role, UpdateCandidateRequest request) {
        Candidate candidate = findByIdOrThrow(id);
        ensureOwnerOrAdmin(candidate, userId, role);

        if (!candidate.getEmail().equalsIgnoreCase(request.email()) && candidateRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }

        candidate.setFirstName(request.firstName());
        candidate.setLastName(request.lastName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setCity(request.city());
        candidate.setSkills(request.skills());

        return candidateMapper.toDto(candidateRepository.save(candidate));
    }

    public CandidateDto uploadCv(Long id, Long userId, String role, MultipartFile file) {
        Candidate candidate = findByIdOrThrow(id);
        ensureOwnerOrAdmin(candidate, userId, role);

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier CV est obligatoire");
        }

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "cv.pdf";
        String contentType = file.getContentType();
        boolean isPdfMime = "application/pdf".equalsIgnoreCase(contentType);
        boolean isPdfExt = originalFilename.toLowerCase().endsWith(".pdf");
        if (!isPdfMime && !isPdfExt) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seuls les fichiers PDF sont acceptés");
        }

        try {
            Files.createDirectories(uploadDir);
            String storedName = "candidate-" + id + ".pdf";
            Path targetPath = uploadDir.resolve(storedName).normalize();
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            candidate.setCvFileName(originalFilename);
            candidate.setCvPath(targetPath.toString());
            return candidateMapper.toDto(candidateRepository.save(candidate));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de l'enregistrement du CV");
        }
    }

    public Resource downloadCv(Long id) {
        Candidate candidate = findByIdOrThrow(id);
        if (!candidate.hasCv()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun CV trouvé pour le candidat " + id);
        }

        try {
            Path path = Paths.get(candidate.getCvPath()).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier CV introuvable");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Chemin de CV invalide");
        }
    }

    private Candidate findByIdOrThrow(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat " + id + " introuvable"));
    }

    private void ensureOwnerOrAdmin(Candidate candidate, Long userId, String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return;
        }
        if (userId == null || !candidate.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé : ce profil n'est pas le vôtre");
        }
    }
}
