package com.smartrecruitment.interview.config;

import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.repository.InterviewRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class InterviewDataSeeder {

    @Bean
    CommandLineRunner seedInterviews(InterviewRepository repository) {
        return args -> {
            if (repository.count() > 0) return;

            Interview i1 = new Interview();
            i1.setApplicationId(1L);
            i1.setJobOfferId(1L);
            i1.setCandidateId(1L);
            i1.setCandidateEmail("amina.benali@example.com");
            i1.setRecruiterId(1L);
            i1.setScheduledAt(Instant.now().plus(1, ChronoUnit.DAYS));
            i1.setDurationMinutes(45);
            i1.setMode(Interview.InterviewMode.VIDEO);
            i1.setMeetingLinkOrLocation("https://meet.jit.si/smartrecruitment-1");
            i1.setStatus(Interview.InterviewStatus.SCHEDULED);

            Interview i2 = new Interview();
            i2.setApplicationId(2L);
            i2.setJobOfferId(2L);
            i2.setCandidateId(2L);
            i2.setCandidateEmail("youssef.elamrani@example.com");
            i2.setRecruiterId(1L);
            i2.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS));
            i2.setDurationMinutes(60);
            i2.setMode(Interview.InterviewMode.ONSITE);
            i2.setMeetingLinkOrLocation("Technopark Casablanca — Salle Atlas");
            i2.setStatus(Interview.InterviewStatus.SCHEDULED);

            repository.saveAll(List.of(i1, i2));
        };
    }
}
