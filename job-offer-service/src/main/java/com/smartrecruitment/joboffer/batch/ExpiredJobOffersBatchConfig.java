package com.smartrecruitment.joboffer.batch;

import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.entity.JobOfferDailyReport;
import com.smartrecruitment.joboffer.repository.JobOfferDailyReportRepository;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.List;

/**
 * Spring Batch configuration for periodic job offer maintenance:
 * 1. Marks published offers past their expiresAt timestamp as EXPIRED.
 * 2. Generates a daily summary report of job offer counts by status.
 */
@Configuration
public class ExpiredJobOffersBatchConfig {

    @Bean
    public Step expireOverdueOffersStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            JobOfferRepository offerRepository
    ) {
        return new StepBuilder("expireOverdueOffersStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    List<JobOffer> expired = offerRepository.findByStatusAndExpiresAtBefore(
                            JobOffer.JobOfferStatus.PUBLISHED,
                            Instant.now()
                    );
                    for (JobOffer offer : expired) {
                        offer.setStatus(JobOffer.JobOfferStatus.EXPIRED);
                    }
                    offerRepository.saveAll(expired);
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Step generateDailyReportStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            JobOfferRepository offerRepository,
            JobOfferDailyReportRepository reportRepository
    ) {
        return new StepBuilder("generateDailyReportStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    JobOfferDailyReport report = new JobOfferDailyReport();
                    report.setTotalPublished(offerRepository.countByStatus(JobOffer.JobOfferStatus.PUBLISHED));
                    report.setTotalExpired(offerRepository.countByStatus(JobOffer.JobOfferStatus.EXPIRED));
                    report.setTotalClosed(offerRepository.countByStatus(JobOffer.JobOfferStatus.CLOSED));
                    report.setTotalDraft(offerRepository.countByStatus(JobOffer.JobOfferStatus.DRAFT));
                    reportRepository.save(report);
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Job expireJobOffersJob(
            JobRepository jobRepository,
            Step expireOverdueOffersStep,
            Step generateDailyReportStep
    ) {
        return new JobBuilder("expireJobOffersJob", jobRepository)
                .start(expireOverdueOffersStep)
                .next(generateDailyReportStep)
                .build();
    }
}
