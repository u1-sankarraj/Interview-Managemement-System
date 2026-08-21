package com.yuvan.interviewscheduler.entity;

import com.yuvan.interviewscheduler.enums.FeedbackVerdict;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Interviewer scorecard submitted after an Interview is COMPLETED.
 * Full submission workflow + validation lands in Part 4.
 */
@Entity
@Table(name = "feedback")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interview_id", nullable = false, unique = true)
    private Interview interview;

    @Column(nullable = false)
    private int technicalScore; // 1-10

    @Column(nullable = false)
    private int communicationScore; // 1-10

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedbackVerdict verdict;

    @Column(length = 2000)
    private String comments;

    @Column(nullable = false, updatable = false)
    private Instant submittedAt;

    @PrePersist
    protected void onCreate() {
        this.submittedAt = Instant.now();
    }
}
