package com.yuvan.interviewscheduler.dto.candidate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String positionApplied;
    private String currentStage;
    private String resumeUrl;
    private Instant createdAt;
}
