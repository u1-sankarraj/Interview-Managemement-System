package com.yuvan.interviewscheduler.dto.interview;

import com.yuvan.interviewscheduler.enums.InterviewMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewScheduleRequest(

        @NotNull(message = "Candidate ID is required")
        Long candidateId,

        @NotNull(message = "Interviewer ID is required")
        Long interviewerId,

        @NotBlank(message = "Round name is required")
        @Size(max = 60, message = "Round name must not exceed 60 characters")
        String roundName,

        @NotNull(message = "Interview mode is required")
        InterviewMode mode,

        @NotNull(message = "Scheduled start time is required")
        @Future(message = "Scheduled start time must be in the future")
        Instant scheduledStart,

        @NotNull(message = "Scheduled end time is required")
        @Future(message = "Scheduled end time must be in the future")
        Instant scheduledEnd,

        @Size(max = 500, message = "Meeting link must not exceed 500 characters")
        String meetingLink,

        @Size(max = 300, message = "Location must not exceed 300 characters")
        String location
) {}
