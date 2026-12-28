package com.smartrecruitment.candidate.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Une version de CV. Le fichier n'est jamais modifié : un nouvel import crée une nouvelle ligne. */
@Entity
@Table(name = "cv_documents")
public class CvDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long candidateId;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String contentType;

    // nom du fichier sur le disque, choisi par le serveur
    @Column(nullable = false, unique = true)
    private String storedName;

    @Column(nullable = false)
    private Instant uploadedAt;

    // envoyé avec au moins une candidature : le fichier doit être conservé
    @Column(nullable = false)
    private boolean submitted = false;

    // supprimé par le candidat, mais conservé car déjà envoyé
    @Column(nullable = false)
    private boolean hidden = false;

    public Long getId() { return id; }
    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
    public boolean isSubmitted() { return submitted; }
    public void setSubmitted(boolean submitted) { this.submitted = submitted; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
}
