package com.smartrecruitment.joboffer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableFeignClients
@SpringBootApplication(scanBasePackages = {"com.smartrecruitment.joboffer", "com.smartrecruitment.common"})
@EntityScan(basePackages = "com.smartrecruitment.joboffer.entity")
@EnableScheduling
public class JobOfferServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(JobOfferServiceApplication.class, args);
    }
}
