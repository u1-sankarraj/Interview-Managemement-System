package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.interview.InterviewRescheduleRequest;
import com.yuvan.interviewscheduler.dto.interview.InterviewResponse;
import com.yuvan.interviewscheduler.dto.interview.InterviewScheduleRequest;
import com.yuvan.interviewscheduler.entity.Candidate;
import com.yuvan.interviewscheduler.entity.Interview;
import com.yuvan.interviewscheduler.entity.User;
import com.yuvan.interviewscheduler.enums.InterviewMode;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import com.yuvan.interviewscheduler.enums.Role;
import com.yuvan.interviewscheduler.exception.InvalidStatusTransitionException;
import com.yuvan.interviewscheduler.exception.ResourceNotFoundException;
import com.yuvan.interviewscheduler.exception.SchedulingConflictException;
import com.yuvan.interviewscheduler.repository.CandidateRepository;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock private InterviewRepository interviewRepository;
    @Mock private CandidateRepository candidateRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    @InjectMocks
    private InterviewService interviewService;

    private Candidate candidate;
    private User interviewer;
    private Instant start;
    private Instant end;

    @BeforeEach
    void setUp() {
        candidate = Candidate.builder()
                .id(1L).fullName("Arun Kumar").email("arun@candidate.com")
                .positionApplied("Backend Developer").build();

        interviewer = User.builder()
                .id(2L).fullName("Priya HR").email("priya@company.com")
                .passwordHash("hash").role(Role.INTERVIEWER).enabled(true).build();

        start = Instant.now().plus(1, ChronoUnit.DAYS);
        end = start.plus(1, ChronoUnit.HOURS);
    }

    // ---------- scheduleInterview ----------

    @Test
    void scheduleInterview_succeeds_whenNoOverlapExists() {
        InterviewScheduleRequest request = new InterviewScheduleRequest(
                1L, 2L, "DSA Round", InterviewMode.ONLINE, start, end, "https://meet.example.com", null);

        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(userRepository.findById(2L)).thenReturn(Optional.of(interviewer));
        when(interviewRepository.findOverlapping(2L, start, end, null)).thenReturn(List.of());
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            i.setId(100L);
            return i;
        });

        InterviewResponse response = interviewService.scheduleInterview(request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getStatus()).isEqualTo(InterviewStatus.SCHEDULED);
        verify(emailService).sendInterviewScheduledEmail(eq("arun@candidate.com"), eq("Arun Kumar"),
                eq("Priya HR"), eq("DSA Round"), eq(start));
    }

    @Test
    void scheduleInterview_throwsSchedulingConflict_whenInterviewerAlreadyBooked() {
        InterviewScheduleRequest request = new InterviewScheduleRequest(
                1L, 2L, "DSA Round", InterviewMode.ONLINE, start, end, null, null);

        Interview existingConflict = Interview.builder().id(50L).build();

        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(userRepository.findById(2L)).thenReturn(Optional.of(interviewer));
        when(interviewRepository.findOverlapping(2L, start, end, null)).thenReturn(List.of(existingConflict));

        assertThatThrownBy(() -> interviewService.scheduleInterview(request))
                .isInstanceOf(SchedulingConflictException.class)
                .hasMessageContaining("overlapping");

        verify(interviewRepository, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void scheduleInterview_rejectsNonInterviewerRoleAssignment() {
        User hrUser = User.builder().id(3L).fullName("HR Person").email("hr@company.com")
                .passwordHash("hash").role(Role.HR).build();

        InterviewScheduleRequest request = new InterviewScheduleRequest(
                1L, 3L, "DSA Round", InterviewMode.ONLINE, start, end, null, null);

        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(userRepository.findById(3L)).thenReturn(Optional.of(hrUser));

        assertThatThrownBy(() -> interviewService.scheduleInterview(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("INTERVIEWER role");

        verify(interviewRepository, never()).findOverlapping(anyLong(), any(), any(), any());
    }

    @Test
    void scheduleInterview_rejectsEndTimeBeforeStartTime() {
        InterviewScheduleRequest request = new InterviewScheduleRequest(
                1L, 2L, "DSA Round", InterviewMode.ONLINE, end, start, null, null); // swapped

        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(userRepository.findById(2L)).thenReturn(Optional.of(interviewer));

        assertThatThrownBy(() -> interviewService.scheduleInterview(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("scheduledEnd must be after scheduledStart");
    }

    @Test
    void scheduleInterview_throwsResourceNotFound_whenCandidateMissing() {
        InterviewScheduleRequest request = new InterviewScheduleRequest(
                999L, 2L, "DSA Round", InterviewMode.ONLINE, start, end, null, null);

        when(candidateRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> interviewService.scheduleInterview(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- rescheduleInterview ----------

    @Test
    void rescheduleInterview_movesTimeAndSetsStatusToRescheduled_whenNoConflict() {
        Interview interview = Interview.builder()
                .id(10L).candidate(candidate).interviewer(interviewer)
                .roundName("System Design").mode(InterviewMode.ONLINE)
                .status(InterviewStatus.SCHEDULED)
                .scheduledStart(start).scheduledEnd(end).build();

        Instant newStart = start.plus(2, ChronoUnit.DAYS);
        Instant newEnd = newStart.plus(1, ChronoUnit.HOURS);
        InterviewRescheduleRequest request = new InterviewRescheduleRequest(newStart, newEnd, null, null, null);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(interviewRepository.findOverlapping(2L, newStart, newEnd, 10L)).thenReturn(List.of());
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewResponse response = interviewService.rescheduleInterview(10L, request);

        assertThat(response.getStatus()).isEqualTo(InterviewStatus.RESCHEDULED);
        assertThat(response.getScheduledStart()).isEqualTo(newStart);
    }

    @Test
    void rescheduleInterview_rejectsForTerminalStatus() {
        Interview cancelled = Interview.builder()
                .id(11L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.CANCELLED).scheduledStart(start).scheduledEnd(end).build();

        InterviewRescheduleRequest request = new InterviewRescheduleRequest(
                start.plus(1, ChronoUnit.DAYS), end.plus(1, ChronoUnit.DAYS), null, null, null);

        when(interviewRepository.findById(11L)).thenReturn(Optional.of(cancelled));

        assertThatThrownBy(() -> interviewService.rescheduleInterview(11L, request))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    // ---------- cancelInterview ----------

    @Test
    void cancelInterview_setsStatusCancelled_andSendsEmail() {
        Interview interview = Interview.builder()
                .id(12L).candidate(candidate).interviewer(interviewer)
                .roundName("HR Round").status(InterviewStatus.SCHEDULED)
                .scheduledStart(start).scheduledEnd(end).build();

        when(interviewRepository.findById(12L)).thenReturn(Optional.of(interview));

        interviewService.cancelInterview(12L);

        assertThat(interview.getStatus()).isEqualTo(InterviewStatus.CANCELLED);
        verify(interviewRepository).save(interview);
        verify(emailService).sendInterviewCancelledEmail("arun@candidate.com", "Arun Kumar", "HR Round");
    }

    @Test
    void cancelInterview_rejectsAlreadyCompletedInterview() {
        Interview interview = Interview.builder()
                .id(13L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.COMPLETED).scheduledStart(start).scheduledEnd(end).build();

        when(interviewRepository.findById(13L)).thenReturn(Optional.of(interview));

        assertThatThrownBy(() -> interviewService.cancelInterview(13L))
                .isInstanceOf(InvalidStatusTransitionException.class);

        verify(interviewRepository, never()).save(any());
    }

    // ---------- getInterview (ownership) ----------

    @Test
    void getInterview_allowsAssignedInterviewer() {
        Interview interview = Interview.builder()
                .id(14L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.SCHEDULED).scheduledStart(start).scheduledEnd(end).build();

        when(interviewRepository.findById(14L)).thenReturn(Optional.of(interview));

        CustomUserDetails principal = new CustomUserDetails(interviewer);

        InterviewResponse response = interviewService.getInterview(14L, principal);
        assertThat(response.getId()).isEqualTo(14L);
    }

    @Test
    void getInterview_deniesUnrelatedInterviewer() {
        Interview interview = Interview.builder()
                .id(15L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.SCHEDULED).scheduledStart(start).scheduledEnd(end).build();

        User otherInterviewer = User.builder().id(99L).fullName("Someone Else")
                .email("someoneelse@company.com").passwordHash("hash").role(Role.INTERVIEWER).build();

        when(interviewRepository.findById(15L)).thenReturn(Optional.of(interview));

        CustomUserDetails principal = new CustomUserDetails(otherInterviewer);

        assertThatThrownBy(() -> interviewService.getInterview(15L, principal))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getInterview_allowsOwningCandidateByEmailMatch() {
        Interview interview = Interview.builder()
                .id(16L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.SCHEDULED).scheduledStart(start).scheduledEnd(end).build();

        User candidateUser = User.builder().id(77L).fullName("Arun Kumar")
                .email("arun@candidate.com").passwordHash("hash").role(Role.CANDIDATE).build();

        when(interviewRepository.findById(16L)).thenReturn(Optional.of(interview));

        CustomUserDetails principal = new CustomUserDetails(candidateUser);

        InterviewResponse response = interviewService.getInterview(16L, principal);
        assertThat(response.getId()).isEqualTo(16L);
    }

    @Test
    void getInterview_deniesUnrelatedCandidate() {
        Interview interview = Interview.builder()
                .id(17L).candidate(candidate).interviewer(interviewer)
                .status(InterviewStatus.SCHEDULED).scheduledStart(start).scheduledEnd(end).build();

        User otherCandidateUser = User.builder().id(88L).fullName("Someone Else")
                .email("someoneelse@candidate.com").passwordHash("hash").role(Role.CANDIDATE).build();

        when(interviewRepository.findById(17L)).thenReturn(Optional.of(interview));

        CustomUserDetails principal = new CustomUserDetails(otherCandidateUser);

        assertThatThrownBy(() -> interviewService.getInterview(17L, principal))
                .isInstanceOf(AccessDeniedException.class);
    }
}
