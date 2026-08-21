package com.yuvan.interviewscheduler.dto.feedback;

import com.yuvan.interviewscheduler.enums.FeedbackVerdict;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeedbackRequest(

        @NotNull(message = "Technical score is required")
        @Min(value = 1, message = "Technical score must be between 1 and 10")
        @Max(value = 10, message = "Technical score must be between 1 and 10")
        Integer technicalScore,

        @NotNull(message = "Communication score is required")
        @Min(value = 1, message = "Communication score must be between 1 and 10")
        @Max(value = 10, message = "Communication score must be between 1 and 10")
        Integer communicationScore,

        @NotNull(message = "Verdict is required")
        FeedbackVerdict verdict,

        @Size(max = 2000, message = "Comments must not exceed 2000 characters")
        String comments
) {}
