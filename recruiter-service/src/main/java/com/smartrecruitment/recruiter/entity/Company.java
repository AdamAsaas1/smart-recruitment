package com.smartrecruitment.recruiter.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

@Entity
@Table(name = "companies")
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    private String industry;
    private String website;
    private String location;

    @Column(length = 2000)
    private String description;

    private Instant createdAt;

    private Boolean documentMatched;
    @Column(unique = true)
    @JsonIgnore
    private String registration;
    @Column(unique = true)
    @JsonIgnore
    private String normalizedName;
    private String country;
    private Boolean logoAvailable;
    private Boolean brochureAvailable;

    public boolean isDocumentMatched() { return Boolean.TRUE.equals(documentMatched); }
    public String getCountry() { return country; }
    public boolean isLogoAvailable() { return Boolean.TRUE.equals(logoAvailable); }
    public boolean isBrochureAvailable() { return Boolean.TRUE.equals(brochureAvailable); }

    public void submit(String country, String registration, boolean logo, boolean brochure) {
        this.country = country;
        this.registration = registration;
        this.normalizedName = name.strip().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
        this.logoAvailable = logo;
        this.brochureAvailable = brochure;
        this.documentMatched = true;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Instant getCreatedAt() { return createdAt; }
}
