package com.smartrecruitment.candidate.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Rapport d'analyse d'un CV pour une offre. Privé : jamais transmis au recruteur. */
@Entity
@Table(name = "cv_analyses")
public class CvAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long candidateId;

    @Column(nullable = false)
    private Long offerId;

    @Column(nullable = false)
    private Long cvId;

    @Column(nullable = false)
    private String cvFileName;

    @Column(nullable = false)
    private Instant createdAt;

    // rapport JSON tel que renvoyé par ai-cv-agent
    @Column(nullable = false, columnDefinition = "text")
    private String report;

    // empreinte du texte de l'offre au moment de l'analyse
    private String offerVersion;

    public Long getId() { return id; }
    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }
    public Long getOfferId() { return offerId; }
    public void setOfferId(Long offerId) { this.offerId = offerId; }
    public Long getCvId() { return cvId; }
    public void setCvId(Long cvId) { this.cvId = cvId; }
    public String getCvFileName() { return cvFileName; }
    public void setCvFileName(String cvFileName) { this.cvFileName = cvFileName; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getOfferVersion() { return offerVersion; }
    public void setOfferVersion(String offerVersion) { this.offerVersion = offerVersion; }
    public String getReport() { return report; }
    public void setReport(String report) { this.report = report; }
}
