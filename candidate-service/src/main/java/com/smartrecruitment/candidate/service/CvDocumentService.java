package com.smartrecruitment.candidate.service;

import com.smartrecruitment.candidate.dto.CvDto;
import com.smartrecruitment.candidate.entity.Candidate;
import com.smartrecruitment.candidate.entity.CvDocument;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import com.smartrecruitment.candidate.repository.CvAnalysisRepository;
import com.smartrecruitment.candidate.repository.CvDocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Gère les versions de CV d'un candidat. Chaque accès est limité au propriétaire. */
@Service
public class CvDocumentService {

    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final CvDocumentRepository cvRepository;
    private final CandidateRepository candidateRepository;
    private final CvAnalysisRepository analysisRepository;
    private final Path versionsDir;

    public CvDocumentService(CvDocumentRepository cvRepository,
                             CandidateRepository candidateRepository,
                             CvAnalysisRepository analysisRepository,
                             @Value("${app.cv.upload-dir:uploads/cv}") String uploadDir) {
        this.cvRepository = cvRepository;
        this.candidateRepository = candidateRepository;
        this.analysisRepository = analysisRepository;
        this.versionsDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("versions");
    }

    public record CvFile(String fileName, String contentType, byte[] content) {}

    public List<CvDto> list(Long userId) {
        return cvRepository.findByCandidateIdAndHiddenFalseOrderByUploadedAtDesc(candidateOf(userId).getId())
                .stream().map(CvDto::from).toList();
    }

    public CvDto upload(Long userId, MultipartFile file) {
        Candidate candidate = candidateOf(userId);
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier CV est obligatoire");
        }
        try {
            byte[] content = file.getBytes();
            String contentType = detectType(content);

            CvDocument cv = new CvDocument();
            cv.setCandidateId(candidate.getId());
            cv.setFileName(cleanName(file.getOriginalFilename(), contentType));
            cv.setContentType(contentType);
            cv.setStoredName(UUID.randomUUID() + (PDF.equals(contentType) ? ".pdf" : ".docx"));
            cv.setUploadedAt(Instant.now());

            Files.createDirectories(versionsDir);
            Files.write(versionsDir.resolve(cv.getStoredName()), content);
            return CvDto.from(cvRepository.save(cv));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de l'enregistrement du CV");
        }
    }

    public CvFile download(Long userId, Long cvId) {
        return read(ownedCv(userId, cvId));
    }

    /** Un CV déjà envoyé disparaît de la liste du candidat, mais le recruteur garde le document reçu. */
    public void delete(Long userId, Long cvId) {
        CvDocument cv = ownedCv(userId, cvId);
        analysisRepository.deleteAll(analysisRepository.findByCvId(cvId)); // les rapports citent le CV
        if (cv.isSubmitted()) {
            cv.setHidden(true);
            cvRepository.save(cv);
            return;
        }
        cvRepository.delete(cv);
        try {
            Files.deleteIfExists(versionsDir.resolve(cv.getStoredName()));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de la suppression du CV");
        }
    }

    // --- appelés par application-service, jamais par le Gateway ---

    public CvDto markSubmitted(Long cvId, Long candidateId) {
        CvDocument cv = cvRepository.findByIdAndCandidateIdAndHiddenFalse(cvId, candidateId)
                .orElseThrow(CvDocumentService::notFound);
        cv.setSubmitted(true);
        return CvDto.from(cvRepository.save(cv));
    }

    public CvFile readSubmitted(Long cvId) {
        return read(cvRepository.findById(cvId).filter(CvDocument::isSubmitted)
                .orElseThrow(CvDocumentService::notFound));
    }

    private CvDocument ownedCv(Long userId, Long cvId) {
        return cvRepository.findByIdAndCandidateIdAndHiddenFalse(cvId, candidateOf(userId).getId())
                .orElseThrow(CvDocumentService::notFound);
    }

    private CvFile read(CvDocument cv) {
        try {
            return new CvFile(cv.getFileName(), cv.getContentType(), Files.readAllBytes(versionsDir.resolve(cv.getStoredName())));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier CV introuvable");
        }
    }

    Candidate candidateOf(Long userId) {
        return candidateRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Créez d'abord votre profil candidat"));
    }

    // 404 et non 403 : on ne révèle pas qu'un CV existe chez un autre candidat
    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "CV introuvable");
    }

    /** Vérifie le contenu réel du fichier, pas seulement son extension. */
    private static String detectType(byte[] content) throws IOException {
        if (new String(content, 0, Math.min(content.length, 5), StandardCharsets.ISO_8859_1).equals("%PDF-")) {
            return PDF;
        }
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                if (entry.getName().equals("word/document.xml")) {
                    return DOCX;
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Format non accepté : importez un fichier PDF ou DOCX");
    }

    private static String cleanName(String original, String contentType) {
        String name = original == null ? "" : original.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty()) {
            name = PDF.equals(contentType) ? "cv.pdf" : "cv.docx";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }
}
