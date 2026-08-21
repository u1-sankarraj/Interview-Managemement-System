package com.yuvan.interviewscheduler.controller;

import com.yuvan.interviewscheduler.dto.interview.InterviewRescheduleRequest;
import com.yuvan.interviewscheduler.dto.interview.InterviewResponse;
import com.yuvan.interviewscheduler.dto.interview.InterviewScheduleRequest;
import com.yuvan.interviewscheduler.dto.interview.InterviewStatusUpdateRequest;
import com.yuvan.interviewscheduler.security.CustomUserDetails;
import com.yuvan.interviewscheduler.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping
    public ResponseEntity<InterviewResponse> schedule(@Valid @RequestBody InterviewScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.scheduleInterview(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InterviewResponse> reschedule(@PathVariable Long id,
                                                          @Valid @RequestBody InterviewRescheduleRequest request) {
        return ResponseEntity.ok(interviewService.rescheduleInterview(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<InterviewResponse> updateStatus(@PathVariable Long id,
                                                            @Valid @RequestBody InterviewStatusUpdateRequest request,
                                                            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(interviewService.updateStatus(id, request.status(), principal));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        interviewService.cancelInterview(id);
        return ResponseEntity.noContent().build();
    }

    // NOTE: literal path "/me" must be declared before "/{id}" so Spring doesn't try to
    // parse "me" as a Long path variable.
    @GetMapping("/me")
    public ResponseEntity<List<InterviewResponse>> myInterviews(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(interviewService.getMyInterviews(principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InterviewResponse> getById(@PathVariable Long id,
                                                       @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(interviewService.getInterview(id, principal));
    }

    @GetMapping("/candidate/{candidateId}")
    public ResponseEntity<List<InterviewResponse>> byCandidate(@PathVariable Long candidateId) {
        return ResponseEntity.ok(interviewService.getByCandidate(candidateId));
    }
}
