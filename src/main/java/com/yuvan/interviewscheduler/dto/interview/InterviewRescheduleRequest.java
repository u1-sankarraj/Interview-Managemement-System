package com.yuvan.interviewscheduler.dto.interview;

import com.yuvan.interviewscheduler.enums.InterviewMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewRescheduleRequest(

        @NotNull(message = "Scheduled start time is required")
        @Future(message = "Scheduled start time must be in the future")
        Instant scheduledStart,

        @NotNull(message = "Scheduled end time is required")
        @Future(message = "Scheduled end time must be in the future")
        Instant scheduledEnd,

        InterviewMode mode,

        @Size(max = 500, message = "Meeting link must not exceed 500 characters")
        String meetingLink,

        @Size(max = 300, message = "Location must not exceed 300 characters")
        String location
) {}
