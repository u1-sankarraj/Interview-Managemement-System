package com.yuvan.interviewscheduler.dto.candidate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CandidateRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        String email,

        @Pattern(regexp = "^$|^[0-9+\\-() ]{7,15}$", message = "Phone number format is invalid")
        String phone,

        @NotBlank(message = "Position applied is required")
        @Size(max = 100, message = "Position must not exceed 100 characters")
        String positionApplied,

        @Size(max = 50, message = "Current stage must not exceed 50 characters")
        String currentStage,

        @Size(max = 500, message = "Resume URL must not exceed 500 characters")
        String resumeUrl
) {}
