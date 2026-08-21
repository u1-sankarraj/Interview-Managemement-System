package com.yuvan.interviewscheduler.dto.interview;

import com.yuvan.interviewscheduler.enums.InterviewStatus;
import jakarta.validation.constraints.NotNull;

public record InterviewStatusUpdateRequest(
        @NotNull(message = "Status is required")
        InterviewStatus status
) {}
