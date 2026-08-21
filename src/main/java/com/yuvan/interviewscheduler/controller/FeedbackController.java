package com.yuvan.interviewscheduler.controller;

import com.yuvan.interviewscheduler.dto.feedback.FeedbackRequest;
import com.yuvan.interviewscheduler.dto.feedback.FeedbackResponse;
import com.yuvan.interviewscheduler.security.CustomUserDetails;
import com.yuvan.interviewscheduler.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping("/interview/{interviewId}")
    public ResponseEntity<FeedbackResponse> submit(@PathVariable Long interviewId,
                                                     @Valid @RequestBody FeedbackRequest request,
                                                     @AuthenticationPrincipal CustomUserDetails principal) {
        FeedbackResponse response = feedbackService.submitFeedback(interviewId, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/interview/{interviewId}")
    public ResponseEntity<FeedbackResponse> getByInterview(@PathVariable Long interviewId,
                                                             @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(feedbackService.getByInterview(interviewId, principal));
    }
}
