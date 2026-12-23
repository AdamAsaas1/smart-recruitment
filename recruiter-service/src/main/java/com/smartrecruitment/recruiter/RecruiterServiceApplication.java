package com.smartrecruitment.recruiter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.smartrecruitment.recruiter", "com.smartrecruitment.common"})
public class RecruiterServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecruiterServiceApplication.class, args);
    }
}
