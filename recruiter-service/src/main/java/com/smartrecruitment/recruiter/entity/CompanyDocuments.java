package com.smartrecruitment.recruiter.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class CompanyDocuments {
    @Id
    private Long companyId;
    private byte[] brochure;
    private byte[] logo;

    protected CompanyDocuments() {}

    public CompanyDocuments(Long companyId, byte[] brochure, byte[] logo) {
        this.companyId = companyId;
        this.brochure = brochure;
        this.logo = logo;
    }

    public byte[] getBrochure() { return brochure; }
    public byte[] getLogo() { return logo; }
}
