package com.smartrecruitment.joboffer.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "job_offer_daily_reports")
public class JobOfferDailyReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant generatedAt;
    private long totalPublished;
    private long totalExpired;
    private long totalClosed;
    private long totalDraft;

    @PrePersist
    void onCreate() {
        generatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Instant getGeneratedAt() { return generatedAt; }
    public long getTotalPublished() { return totalPublished; }
    public void setTotalPublished(long totalPublished) { this.totalPublished = totalPublished; }
    public long getTotalExpired() { return totalExpired; }
    public void setTotalExpired(long totalExpired) { this.totalExpired = totalExpired; }
    public long getTotalClosed() { return totalClosed; }
    public void setTotalClosed(long totalClosed) { this.totalClosed = totalClosed; }
    public long getTotalDraft() { return totalDraft; }
    public void setTotalDraft(long totalDraft) { this.totalDraft = totalDraft; }
}
