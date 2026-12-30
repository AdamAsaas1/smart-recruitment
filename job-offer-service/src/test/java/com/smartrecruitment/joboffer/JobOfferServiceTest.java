package com.smartrecruitment.joboffer;

import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.repository.JobOfferDailyReportRepository;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureGraphQlTester
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:joboffer_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.enabled=false",
        "app.seed.enabled=false"
})
class JobOfferServiceTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @Autowired
    private JobOfferRepository offerRepository;

    @Autowired
    private JobOfferDailyReportRepository reportRepository;

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private Job expireJobOffersJob;

    @Autowired
    private com.smartrecruitment.joboffer.service.JobOfferService offers;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void importedDraftIsPrivateUntilPublication() {
        JobOffer draft = new JobOffer();
        draft.setTitle("Analyste");
        draft.setDescription("Analyse des besoins");
        draft.setCompanyId(74L);
        draft.setCompanyName("Atlas");
        draft.attachSource(null, "Atlas", "");
        draft.setStatus(JobOffer.JobOfferStatus.DRAFT);
        Long id = offerRepository.saveAndFlush(draft).getId();

        assertThat(offers.listAll()).extracting(JobOffer::getId).doesNotContain(id);
        var error = org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.web.server.ResponseStatusException.class, () -> offers.publicOffer(id));
        assertThat(error.getStatusCode().value()).isEqualTo(404);

        draft.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
        offerRepository.saveAndFlush(draft);
        assertThat(offers.publicOffer(id).getTitle()).isEqualTo("Analyste");
        assertThat(offers.listAll()).extracting(JobOffer::getId).contains(id);
    }

    @Test
    void shouldSearchViaGraphQlAndExpireOverdueOffersViaSpringBatch() throws Exception {
        JobOffer active = new JobOffer();
        active.setTitle("Développeur Fullstack Java/Angular");
        active.setDescription("Microservices Spring Boot et GraphQL");
        active.setCompanyId(1L);
        active.setCompanyName("TechNova");
        active.setLocation("Casablanca");
        active.setContractType(JobOffer.ContractType.CDI);
        active.setRemoteMode(JobOffer.RemoteMode.REMOTE);
        active.setSalaryMin(18000);
        active.setSalaryMax(25000);
        active.setRequiredSkills(List.of("Java", "GraphQL"));
        active.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
        active.setExpiresAt(Instant.now().plus(10, ChronoUnit.DAYS));
        offerRepository.save(active);

        JobOffer overdue = new JobOffer();
        overdue.setTitle("Ancienne Offre Expirée");
        overdue.setDescription("Offre de test expirée");
        overdue.setCompanyId(1L);
        overdue.setStatus(JobOffer.JobOfferStatus.PUBLISHED);
        overdue.setExpiresAt(Instant.now().minus(2, ChronoUnit.DAYS));
        offerRepository.save(overdue);

        graphQlTester.document("""
                query {
                  searchJobOffers(filter: { keyword: "GraphQL", remoteMode: REMOTE, minSalary: 20000 }) {
                    totalElements
                    content {
                      title
                      remoteMode
                    }
                  }
                }
                """)
                .execute()
                .path("searchJobOffers.totalElements").entity(Integer.class).isEqualTo(1)
                .path("searchJobOffers.content[0].title").entity(String.class).isEqualTo("Développeur Fullstack Java/Angular");

        JobExecution execution = jobLauncher.run(
                expireJobOffersJob,
                new JobParametersBuilder().addLong("ts", System.currentTimeMillis()).toJobParameters()
        );
        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(offerRepository.findById(overdue.getId()).orElseThrow().getStatus())
                .isEqualTo(JobOffer.JobOfferStatus.EXPIRED);
        assertThat(reportRepository.count()).isGreaterThanOrEqualTo(1);
    }
}
