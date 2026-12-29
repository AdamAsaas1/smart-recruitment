package com.smartrecruitment.joboffer.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "job_offers", uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "linkedin_id"}))
public class JobOffer {

    public enum ContractType { CDI, CDD, FREELANCE, INTERNSHIP }
    public enum RemoteMode { ONSITE, HYBRID, REMOTE }
    public enum JobOfferStatus { DRAFT, PUBLISHED, EXPIRED, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 4000, nullable = false)
    private String description;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "linkedin_id")
    private String linkedinId;
    private String sourceCompany;
    private String sourceDate;
    private Boolean companyConfirmed;

    public String getLinkedinId() { return linkedinId; }
    public String getLinkedinUrl() { return linkedinId == null ? null : "https://www.linkedin.com/jobs/view/" + linkedinId + "/"; }
    public String getSourceCompany() { return sourceCompany; }
    public String getSourceDate() { return sourceDate; }
    public boolean isCompanyConfirmed() { return Boolean.TRUE.equals(companyConfirmed); }
    public boolean isImported() { return companyConfirmed != null || linkedinId != null; }
    public void confirmCompany() { companyConfirmed = true; }

    public void attachSource(String id, String company, String date) {
        linkedinId = id;
        sourceCompany = company;
        sourceDate = date;
        companyConfirmed = companyName.equalsIgnoreCase(company.strip());
    }

    private String companyName;
    private Long recruiterId;
    private String location;

    @Enumerated(EnumType.STRING)
    private ContractType contractType = ContractType.CDI;

    @Enumerated(EnumType.STRING)
    private RemoteMode remoteMode = RemoteMode.HYBRID;

    private Integer salaryMin;
    private Integer salaryMax;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_offer_skills", joinColumns = @JoinColumn(name = "job_offer_id"))
    @Column(name = "skill")
    private List<String> requiredSkills = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobOfferStatus status = JobOfferStatus.DRAFT;

    private Instant publishedAt;
    private Instant expiresAt;
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public Long getRecruiterId() { return recruiterId; }
    public void setRecruiterId(Long recruiterId) { this.recruiterId = recruiterId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public ContractType getContractType() { return contractType; }
    public void setContractType(ContractType contractType) { this.contractType = contractType; }
    public RemoteMode getRemoteMode() { return remoteMode; }
    public void setRemoteMode(RemoteMode remoteMode) { this.remoteMode = remoteMode; }
    public Integer getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Integer salaryMin) { this.salaryMin = salaryMin; }
    public Integer getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Integer salaryMax) { this.salaryMax = salaryMax; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
    public JobOfferStatus getStatus() { return status; }
    public void setStatus(JobOfferStatus status) { this.status = status; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
}
