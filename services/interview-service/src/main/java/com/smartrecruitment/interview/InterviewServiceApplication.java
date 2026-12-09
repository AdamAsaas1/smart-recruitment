    package com.smartrecruitment.interview;

    import org.springframework.boot.SpringApplication;
    import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

    /** Planification des entretiens (date, mode, lieu) et publication de l'evenement interview.scheduled. */
    @SpringBootApplication
@EnableFeignClients
    public class InterviewServiceApplication {

        public static void main(String[] args) {
            SpringApplication.run(InterviewServiceApplication.class, args);
        }
    }
