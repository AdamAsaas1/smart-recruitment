package com.smartrecruitment.joboffer.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class JobOfferBatchScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobOfferBatchScheduler.class);

    private final JobLauncher jobLauncher;
    private final Job expireJobOffersJob;

    public JobOfferBatchScheduler(JobLauncher jobLauncher, Job expireJobOffersJob) {
        this.jobLauncher = jobLauncher;
        this.expireJobOffersJob = expireJobOffersJob;
    }

    @Scheduled(cron = "${app.batch.expire-cron:0 0 2 * * *}")
    public void runExpirationBatch() {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("timestamp", System.currentTimeMillis())
                    .toJobParameters();
            jobLauncher.run(expireJobOffersJob, params);
        } catch (Exception e) {
            log.error("Failed to run expireJobOffersJob", e);
        }
    }
}
