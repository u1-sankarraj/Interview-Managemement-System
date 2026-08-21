package com.yuvan.interviewscheduler.dto.feedback;

import com.yuvan.interviewscheduler.enums.FeedbackVerdict;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackResponse {
    private Long id;
    private Long interviewId;
    private String candidateName;
    private String interviewerName;
    private int technicalScore;
    private int communicationScore;
    private FeedbackVerdict verdict;
    private String comments;
    private Instant submittedAt;
}
