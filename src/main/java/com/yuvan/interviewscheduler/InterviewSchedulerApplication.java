package com.yuvan.interviewscheduler;

import com.yuvan.interviewscheduler.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point for the Interview Lifecycle & Scheduling Platform.
 *
 * Modules delivered across parts:
 *  Part 1 - domain model, repositories, DB/Docker wiring   (this file)
 *  Part 2 - JWT auth + Spring Security + RBAC
 *  Part 3 - scheduling services + REST controllers + DTO validation
 *  Part 4 - feedback module + Swagger + async email notifications
 *  Part 5 - test suite + final Docker polish
 */
@EnableAsync
@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class InterviewSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(InterviewSchedulerApplication.class, args);
    }
}
