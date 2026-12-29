package com.smartrecruitment.joboffer.service;

import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class JobOfferService {

    private final JobOfferRepository repository;

    public JobOfferService(JobOfferRepository repository) {
        this.repository = repository;
    }

    public record JobOfferFilter(
            String keyword,
            String location,
            JobOffer.ContractType contractType,
            JobOffer.RemoteMode remoteMode,
            Integer minSalary,
            String skill,
            Long companyId,
            JobOffer.JobOfferStatus status
    ) {}

    public record JobOfferInput(
            String title,
            String description,
            Long companyId,
            String companyName,
            Long recruiterId,
            String location,
            JobOffer.ContractType contractType,
            JobOffer.RemoteMode remoteMode,
            Integer salaryMin,
            Integer salaryMax,
            List<String> requiredSkills,
            String expiresAt,
            Boolean publishImmediately
    ) {}

    public Page<JobOffer> search(JobOfferFilter filter, int page, int size) {
        Specification<JobOffer> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.or(cb.and(cb.isNull(root.get("linkedinId")), cb.isNull(root.get("companyConfirmed"))),
                    cb.notEqual(root.get("status"), JobOffer.JobOfferStatus.DRAFT)));
            if (filter != null) {
                if (filter.keyword() != null && !filter.keyword().isBlank()) {
                    String pattern = "%" + filter.keyword().toLowerCase() + "%";
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("title")), pattern),
                            cb.like(cb.lower(root.get("description")), pattern)
                    ));
                }
                if (filter.location() != null && !filter.location().isBlank()) {
                    predicates.add(cb.like(cb.lower(root.get("location")), "%" + filter.location().toLowerCase() + "%"));
                }
                if (filter.contractType() != null) {
                    predicates.add(cb.equal(root.get("contractType"), filter.contractType()));
                }
                if (filter.remoteMode() != null) {
                    predicates.add(cb.equal(root.get("remoteMode"), filter.remoteMode()));
                }
                if (filter.minSalary() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("salaryMax"), filter.minSalary()));
                }
                if (filter.skill() != null && !filter.skill().isBlank()) {
                    Join<JobOffer, String> skillsJoin = root.join("requiredSkills");
                    predicates.add(cb.equal(cb.lower(skillsJoin), filter.skill().toLowerCase()));
                    query.distinct(true);
                }
                if (filter.companyId() != null) {
                    predicates.add(cb.equal(root.get("companyId"), filter.companyId()));
                }
                if (filter.status() != null) {
                    predicates.add(cb.equal(root.get("status"), filter.status()));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return repository.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Transactional
    public JobOffer create(JobOfferInput input) {
        JobOffer offer = new JobOffer();
        offer.setTitle(input.title());
        offer.setDescription(input.description());
        offer.setCompanyId(input.companyId());
        offer.setCompanyName(input.companyName());
        offer.setRecruiterId(input.recruiterId());
        offer.setLocation(input.location());
        offer.setContractType(input.contractType() != null ? input.contractType() : JobOffer.ContractType.CDI);
        offer.setRemoteMode(input.remoteMode() != null ? input.remoteMode() : JobOffer.RemoteMode.HYBRID);
        offer.setSalaryMin(input.salaryMin());
        offer.setSalaryMax(input.salaryMax());
        offer.setRequiredSkills(input.requiredSkills() != null ? new ArrayList<>(input.requiredSkills()) : new ArrayList<>());

        if (input.expiresAt() != null && !input.expiresAt().isBlank()) {
            offer.setExpiresAt(Instant.parse(input.expiresAt()));
        } else {
            offer.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));
        }

        if (Boolean.TRUE.equals(input.publishImmediately())) {
            offer.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
            offer.setPublishedAt(Instant.now());
        } else {
            offer.setStatus(JobOffer.JobOfferStatus.DRAFT);
        }
        return repository.save(offer);
    }

    @Transactional
    public JobOffer publish(Long id) {
        JobOffer offer = getById(id);
        if (offer.isImported() && (!offer.isCompanyConfirmed() || offer.getExpiresAt() == null
                || !offer.getExpiresAt().isAfter(Instant.now()) || offer.getContractType() == null
                || offer.getRemoteMode() == null || offer.getTitle().isBlank() || offer.getDescription().isBlank())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Vérifiez l’entreprise, les champs requis et la date limite");
        }
        offer.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
        offer.setPublishedAt(Instant.now());
        return repository.save(offer);
    }

    @Transactional
    public JobOffer close(Long id) {
        JobOffer offer = getById(id);
        offer.setStatus(JobOffer.JobOfferStatus.CLOSED);
        return repository.save(offer);
    }

    public JobOffer getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job offer not found: " + id));
    }

    public JobOffer publicOffer(Long id) {
        JobOffer offer = getById(id);
        if (offer.isImported() && offer.getStatus() == JobOffer.JobOfferStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return offer;
    }

    public List<JobOffer> listAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(o -> !o.isImported() || o.getStatus() != JobOffer.JobOfferStatus.DRAFT)
                .toList();
    }
}
