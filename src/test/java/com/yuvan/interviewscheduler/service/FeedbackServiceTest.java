package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.feedback.FeedbackRequest;
import com.yuvan.interviewscheduler.dto.feedback.FeedbackResponse;
import com.yuvan.interviewscheduler.entity.Candidate;
import com.yuvan.interviewscheduler.entity.Feedback;
import com.yuvan.interviewscheduler.entity.Interview;
import com.yuvan.interviewscheduler.entity.User;
import com.yuvan.interviewscheduler.enums.FeedbackVerdict;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import com.yuvan.interviewscheduler.enums.Role;
import com.yuvan.interviewscheduler.exception.FeedbackAlreadyExistsException;
import com.yuvan.interviewscheduler.exception.InvalidStatusTransitionException;
import com.yuvan.interviewscheduler.repository.FeedbackRepository;
import com.yuvan.interviewscheduler.repository.InterviewRepository;
import com.yuvan.interviewscheduler.repository.UserRepository;
import com.yuvan.interviewscheduler.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock private FeedbackRepository feedbackRepository;
    @Mock private InterviewRepository interviewRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    @InjectMocks
    private FeedbackService feedbackService;

    private Candidate candidate;
    private User interviewer;
    private Interview interview;

    @BeforeEach
    void setUp() {
        candidate = Candidate.builder().id(1L).fullName("Arun Kumar").email("arun@candidate.com")
                .positionApplied("Backend Developer").build();

        interviewer = User.builder().id(2L).fullName("Priya HR").email("priya@company.com")
                .passwordHash("hash").role(Role.INTERVIEWER).build();

        interview = Interview.builder()
                .id(10L).candidate(candidate).interviewer(interviewer)
                .roundName("DSA Round").status(InterviewStatus.SCHEDULED)
                .scheduledStart(Instant.now()).scheduledEnd(Instant.now().plusSeconds(3600))
                .build();
    }

    @Test
    void submitFeedback_savesFeedback_andAutoCompletesInterview() {
        FeedbackRequest request = new FeedbackRequest(8, 7, FeedbackVerdict.HIRE, "Solid candidate");
        CustomUserDetails principal = new CustomUserDetails(interviewer);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(feedbackRepository.existsByInterviewId(10L)).thenReturn(false);
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> {
            Feedback f = inv.getArgument(0);
            f.setId(500L);
            f.setSubmittedAt(Instant.now());
            return f;
        });
        when(userRepository.findByRole(Role.HR)).thenReturn(List.of());

        FeedbackResponse response = feedbackService.submitFeedback(10L, request, principal);

        assertThat(response.getId()).isEqualTo(500L);
        assertThat(response.getVerdict()).isEqualTo(FeedbackVerdict.HIRE);
        assertThat(interview.getStatus()).isEqualTo(InterviewStatus.COMPLETED);
        verify(interviewRepository).save(interview);
    }

    @Test
    void submitFeedback_rejectsWhenCallerIsNotAssignedInterviewer() {
        User otherInterviewer = User.builder().id(99L).fullName("Someone Else")
                .email("someoneelse@company.com").passwordHash("hash").role(Role.INTERVIEWER).build();

        FeedbackRequest request = new FeedbackRequest(8, 7, FeedbackVerdict.HIRE, null);
        CustomUserDetails principal = new CustomUserDetails(otherInterviewer);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThatThrownBy(() -> feedbackService.submitFeedback(10L, request, principal))
                .isInstanceOf(AccessDeniedException.class);

        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void submitFeedback_rejectsDuplicateSubmission() {
        FeedbackRequest request = new FeedbackRequest(8, 7, FeedbackVerdict.HIRE, null);
        CustomUserDetails principal = new CustomUserDetails(interviewer);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(feedbackRepository.existsByInterviewId(10L)).thenReturn(true);

        assertThatThrownBy(() -> feedbackService.submitFeedback(10L, request, principal))
                .isInstanceOf(FeedbackAlreadyExistsException.class);

        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void submitFeedback_rejectsForCancelledInterview() {
        interview.setStatus(InterviewStatus.CANCELLED);
        FeedbackRequest request = new FeedbackRequest(8, 7, FeedbackVerdict.HIRE, null);
        CustomUserDetails principal = new CustomUserDetails(interviewer);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThatThrownBy(() -> feedbackService.submitFeedback(10L, request, principal))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void getByInterview_deniesCandidateAccess() {
        User candidateUser = User.builder().id(77L).fullName("Arun Kumar")
                .email("arun@candidate.com").passwordHash("hash").role(Role.CANDIDATE).build();
        CustomUserDetails principal = new CustomUserDetails(candidateUser);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThatThrownBy(() -> feedbackService.getByInterview(10L, principal))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getByInterview_allowsHrAccess() {
        User hrUser = User.builder().id(3L).fullName("HR Person").email("hr@company.com")
                .passwordHash("hash").role(Role.HR).build();
        CustomUserDetails principal = new CustomUserDetails(hrUser);

        Feedback feedback = Feedback.builder().id(500L).interview(interview)
                .technicalScore(8).communicationScore(7).verdict(FeedbackVerdict.HIRE)
                .submittedAt(Instant.now()).build();

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(feedbackRepository.findByInterviewId(10L)).thenReturn(Optional.of(feedback));

        FeedbackResponse response = feedbackService.getByInterview(10L, principal);

        assertThat(response.getId()).isEqualTo(500L);
        assertThat(response.getTechnicalScore()).isEqualTo(8);
    }
}
