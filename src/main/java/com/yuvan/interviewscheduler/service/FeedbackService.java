package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.feedback.FeedbackRequest;
import com.yuvan.interviewscheduler.dto.feedback.FeedbackResponse;
import com.yuvan.interviewscheduler.entity.Feedback;
import com.yuvan.interviewscheduler.entity.Interview;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import com.yuvan.interviewscheduler.enums.Role;
import com.yuvan.interviewscheduler.exception.FeedbackAlreadyExistsException;
import com.yuvan.interviewscheduler.exception.InvalidStatusTransitionException;
import com.yuvan.interviewscheduler.exception.ResourceNotFoundException;
import com.yuvan.interviewscheduler.repository.FeedbackRepository;
import com.yuvan.interviewscheduler.repository.InterviewRepository;
import com.yuvan.interviewscheduler.repository.UserRepository;
import com.yuvan.interviewscheduler.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private static final Set<InterviewStatus> NOT_ELIGIBLE_FOR_FEEDBACK =
            EnumSet.of(InterviewStatus.CANCELLED, InterviewStatus.NO_SHOW);

    private final FeedbackRepository feedbackRepository;
    private final InterviewRepository interviewRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Transactional
    public FeedbackResponse submitFeedback(Long interviewId, FeedbackRequest request, CustomUserDetails principal) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + interviewId));

        boolean isAssignedInterviewer = interview.getInterviewer().getId().equals(principal.getId());
        if (!isAssignedInterviewer) {
            throw new AccessDeniedException("Only the interviewer assigned to this interview can submit feedback");
        }

        if (NOT_ELIGIBLE_FOR_FEEDBACK.contains(interview.getStatus())) {
            throw new InvalidStatusTransitionException(
                    "Cannot submit feedback for an interview that is " + interview.getStatus());
        }

        if (feedbackRepository.existsByInterviewId(interviewId)) {
            throw new FeedbackAlreadyExistsException(interviewId);
        }

        Feedback feedback = Feedback.builder()
                .interview(interview)
                .technicalScore(request.technicalScore())
                .communicationScore(request.communicationScore())
                .verdict(request.verdict())
                .comments(request.comments())
                .build();

        Feedback saved = feedbackRepository.save(feedback);

        // Submitting feedback closes the loop on this interview round.
        interview.setStatus(InterviewStatus.COMPLETED);
        interviewRepository.save(interview);

        // Best-effort notification to HR/ADMIN that a verdict has landed. In a real org this
        // would look up the assigned HR owner; here we notify all HR users for simplicity.
        userRepository.findByRole(Role.HR).forEach(hr ->
                emailService.sendFeedbackSubmittedEmail(
                        hr.getEmail(),
                        interview.getCandidate().getFullName(),
                        interview.getRoundName(),
                        request.verdict().name()));

        return toResponse(saved, interview);
    }

    public FeedbackResponse getByInterview(Long interviewId, CustomUserDetails principal) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + interviewId));

        Role role = principal.getUser().getRole();
        boolean isPrivileged = role == Role.HR || role == Role.ADMIN;
        boolean isAssignedInterviewer = role == Role.INTERVIEWER && interview.getInterviewer().getId().equals(principal.getId());

        if (!isPrivileged && !isAssignedInterviewer) {
            throw new AccessDeniedException("You do not have permission to view this feedback");
        }

        Feedback feedback = feedbackRepository.findByInterviewId(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("No feedback submitted yet for interview id: " + interviewId));

        return toResponse(feedback, interview);
    }

    private FeedbackResponse toResponse(Feedback feedback, Interview interview) {
        return FeedbackResponse.builder()
                .id(feedback.getId())
                .interviewId(interview.getId())
                .candidateName(interview.getCandidate().getFullName())
                .interviewerName(interview.getInterviewer().getFullName())
                .technicalScore(feedback.getTechnicalScore())
                .communicationScore(feedback.getCommunicationScore())
                .verdict(feedback.getVerdict())
                .comments(feedback.getComments())
                .submittedAt(feedback.getSubmittedAt())
                .build();
    }
}
