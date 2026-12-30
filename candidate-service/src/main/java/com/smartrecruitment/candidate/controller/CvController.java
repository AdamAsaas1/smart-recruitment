package com.smartrecruitment.candidate.controller;

import com.smartrecruitment.candidate.dto.CvDto;
import com.smartrecruitment.candidate.service.CvDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/candidates/me/cvs")
@Tag(name = "Mes CV", description = "Versions de CV du candidat connecté")
public class CvController {

    private final CvDocumentService cvService;

    public CvController(CvDocumentService cvService) {
        this.cvService = cvService;
    }

    @GetMapping
    @Operation(summary = "Lister mes CV")
    public List<CvDto> list(@RequestHeader("X-User-Id") Long userId) {
        return cvService.list(userId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Importer une version de CV (PDF ou DOCX)")
    public CvDto upload(@RequestHeader("X-User-Id") Long userId, @RequestParam("file") MultipartFile file) {
        return cvService.upload(userId, file);
    }

    @GetMapping("/{cvId}/file")
    @Operation(summary = "Consulter un de mes CV")
    public ResponseEntity<byte[]> download(@RequestHeader("X-User-Id") Long userId, @PathVariable Long cvId) {
        return toResponse(cvService.download(userId, cvId));
    }

    @DeleteMapping("/{cvId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un de mes CV")
    public void delete(@RequestHeader("X-User-Id") Long userId, @PathVariable Long cvId) {
        cvService.delete(userId, cvId);
    }

    static ResponseEntity<byte[]> toResponse(CvDocumentService.CvFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}
