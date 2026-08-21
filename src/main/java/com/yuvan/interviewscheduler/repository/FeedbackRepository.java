package com.yuvan.interviewscheduler.repository;

import com.yuvan.interviewscheduler.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByInterviewId(Long interviewId);

    boolean existsByInterviewId(Long interviewId);
}
