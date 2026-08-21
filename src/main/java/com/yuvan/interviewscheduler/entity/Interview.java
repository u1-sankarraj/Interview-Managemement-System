package com.yuvan.interviewscheduler.entity;

import com.yuvan.interviewscheduler.enums.InterviewMode;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Represents a single scheduled interview round between a Candidate and an Interviewer (User).
 * Conflict-detection (interviewer double-booking) is enforced in the service layer, Part 3.
 */
@Entity
@Table(name = "interview", indexes = {
        @Index(name = "idx_interview_interviewer_time", columnList = "interviewer_id, scheduledStart"),
        @Index(name = "idx_interview_candidate", columnList = "candidate_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Interview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interviewer_id", nullable = false)
    private User interviewer;

    @Column(nullable = false, length = 60)
    private String roundName; // e.g. "DSA Round", "System Design", "HR Round"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterviewMode mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    @Column(nullable = false)
    private Instant scheduledStart;

    @Column(nullable = false)
    private Instant scheduledEnd;

    @Column(length = 500)
    private String meetingLink;

    @Column(length = 300)
    private String location; // for ONSITE mode

    @OneToOne(mappedBy = "interview", cascade = CascadeType.ALL, orphanRemoval = true)
    private Feedback feedback;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
