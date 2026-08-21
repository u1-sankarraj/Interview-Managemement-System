package com.yuvan.interviewscheduler.dto.interview;

import com.yuvan.interviewscheduler.enums.InterviewMode;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewResponse {
    private Long id;
    private Long candidateId;
    private String candidateName;
    private Long interviewerId;
    private String interviewerName;
    private String roundName;
    private InterviewMode mode;
    private InterviewStatus status;
    private Instant scheduledStart;
    private Instant scheduledEnd;
    private String meetingLink;
    private String location;
    private boolean feedbackSubmitted;
}
