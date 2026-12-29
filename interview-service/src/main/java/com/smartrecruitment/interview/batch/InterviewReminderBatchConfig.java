package com.smartrecruitment.interview.batch;

import com.smartrecruitment.common.events.InterviewReminderEvent;
import com.smartrecruitment.common.events.RabbitMQConstants;
import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.repository.InterviewRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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
import java.time.temporal.ChronoUnit;
import java.util.List;

@Configuration
public class InterviewReminderBatchConfig {

    @Bean
    public Step sendUpcomingRemindersStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            InterviewRepository interviewRepository,
            RabbitTemplate rabbitTemplate
    ) {
        return new StepBuilder("sendUpcomingRemindersStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    Instant now = Instant.now();
                    Instant next24h = now.plus(24, ChronoUnit.HOURS);
                    List<Interview> upcoming = interviewRepository
                            .findByStatusInAndReminderSentFalseAndScheduledAtBetween(
                                    List.of(Interview.InterviewStatus.SCHEDULED, Interview.InterviewStatus.RESCHEDULED),
                                    now,
                                    next24h
                            );
                    for (Interview interview : upcoming) {
                        rabbitTemplate.convertAndSend(
                                RabbitMQConstants.EXCHANGE_NAME,
                                RabbitMQConstants.INTERVIEW_REMINDER_KEY,
                                new InterviewReminderEvent(
                                        interview.getId(),
                                        interview.getCandidateId(),
                                        interview.getCandidateEmail(),
                                        interview.getRecruiterId(),
                                        interview.getScheduledAt(),
                                        interview.getMode().name(),
                                        interview.getMeetingLinkOrLocation()
                                )
                        );
                        interview.setReminderSent(true);
                    }
                    interviewRepository.saveAll(upcoming);
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Job interviewReminderJob(JobRepository jobRepository, Step sendUpcomingRemindersStep) {
        return new JobBuilder("interviewReminderJob", jobRepository)
                .start(sendUpcomingRemindersStep)
                .build();
    }
}
