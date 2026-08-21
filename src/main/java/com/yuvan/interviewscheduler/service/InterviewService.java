package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.interview.InterviewRescheduleRequest;
import com.yuvan.interviewscheduler.dto.interview.InterviewResponse;
import com.yuvan.interviewscheduler.dto.interview.InterviewScheduleRequest;
import com.yuvan.interviewscheduler.entity.Candidate;
import com.yuvan.interviewscheduler.entity.Interview;
import com.yuvan.interviewscheduler.entity.User;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import com.yuvan.interviewscheduler.enums.Role;
import com.yuvan.interviewscheduler.exception.InvalidStatusTransitionException;
import com.yuvan.interviewscheduler.exception.ResourceNotFoundException;
import com.yuvan.interviewscheduler.exception.SchedulingConflictException;
import com.yuvan.interviewscheduler.repository.CandidateRepository;
import com.yuvan.interviewscheduler.repository.InterviewRepository;
import com.yuvan.interviewscheduler.repository.UserRepository;
import com.yuvan.interviewscheduler.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final CandidateRepository candidateRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    // Legal lifecycle transitions out of each status. Anything not listed here is rejected.
    private static final Set<InterviewStatus> TERMINAL_STATUSES =
            EnumSet.of(InterviewStatus.COMPLETED, InterviewStatus.CANCELLED, InterviewStatus.NO_SHOW);

    @Transactional
    public InterviewResponse scheduleInterview(InterviewScheduleRequest request) {
        Candidate candidate = candidateRepository.findById(request.candidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + request.candidateId()));

        User interviewer = userRepository.findById(request.interviewerId())
                .orElseThrow(() -> new ResourceNotFoundException("Interviewer not found with id: " + request.interviewerId()));

        if (interviewer.getRole() != Role.INTERVIEWER) {
            throw new IllegalArgumentException("Assigned user must have the INTERVIEWER role");
        }

        if (!request.scheduledEnd().isAfter(request.scheduledStart())) {
            throw new IllegalArgumentException("scheduledEnd must be after scheduledStart");
        }

        assertNoOverlap(interviewer.getId(), request.scheduledStart(), request.scheduledEnd(), null);

        Interview interview = Interview.builder()
                .candidate(candidate)
                .interviewer(interviewer)
                .roundName(request.roundName())
                .mode(request.mode())
                .status(InterviewStatus.SCHEDULED)
                .scheduledStart(request.scheduledStart())
                .scheduledEnd(request.scheduledEnd())
                .meetingLink(request.meetingLink())
                .location(request.location())
                .build();

        Interview saved = interviewRepository.save(interview);

        emailService.sendInterviewScheduledEmail(
                candidate.getEmail(), candidate.getFullName(),
                interviewer.getFullName(), interview.getRoundName(), interview.getScheduledStart());

        return toResponse(saved);
    }

    @Transactional
    public InterviewResponse rescheduleInterview(Long id, InterviewRescheduleRequest request) {
        Interview interview = findOrThrow(id);

        if (TERMINAL_STATUSES.contains(interview.getStatus())) {
            throw new InvalidStatusTransitionException(
                    "Cannot reschedule an interview that is already " + interview.getStatus());
        }

        if (!request.scheduledEnd().isAfter(request.scheduledStart())) {
            throw new IllegalArgumentException("scheduledEnd must be after scheduledStart");
        }

        assertNoOverlap(interview.getInterviewer().getId(), request.scheduledStart(), request.scheduledEnd(), id);

        interview.setScheduledStart(request.scheduledStart());
        interview.setScheduledEnd(request.scheduledEnd());
        if (request.mode() != null) {
            interview.setMode(request.mode());
        }
        if (request.meetingLink() != null) {
            interview.setMeetingLink(request.meetingLink());
        }
        if (request.location() != null) {
            interview.setLocation(request.location());
        }
        interview.setStatus(InterviewStatus.RESCHEDULED);

        return toResponse(interviewRepository.save(interview));
    }

    @Transactional
    public InterviewResponse updateStatus(Long id, InterviewStatus newStatus, CustomUserDetails principal) {
        Interview interview = findOrThrow(id);

        boolean isPrivileged = principal.getUser().getRole() == Role.HR || principal.getUser().getRole() == Role.ADMIN;
        boolean isAssignedInterviewer = principal.getUser().getRole() == Role.INTERVIEWER
                && interview.getInterviewer().getId().equals(principal.getId());

        if (!isPrivileged && !isAssignedInterviewer) {
            throw new AccessDeniedException("Only the assigned interviewer or HR/Admin can update this interview's status");
        }

        if (TERMINAL_STATUSES.contains(interview.getStatus())) {
            throw new InvalidStatusTransitionException(
                    "Interview is already in a terminal state: " + interview.getStatus());
        }

        interview.setStatus(newStatus);
        return toResponse(interviewRepository.save(interview));
    }

    @Transactional
    public void cancelInterview(Long id) {
        Interview interview = findOrThrow(id);

        if (TERMINAL_STATUSES.contains(interview.getStatus())) {
            throw new InvalidStatusTransitionException(
                    "Cannot cancel an interview that is already " + interview.getStatus());
        }

        interview.setStatus(InterviewStatus.CANCELLED);
        interviewRepository.save(interview);

        emailService.sendInterviewCancelledEmail(
                interview.getCandidate().getEmail(), interview.getCandidate().getFullName(), interview.getRoundName());
    }

    /**
     * Record-level ownership check: HR/ADMIN see everything, an INTERVIEWER may only see
     * interviews assigned to them, and a CANDIDATE may only see their own interviews.
     */
    public InterviewResponse getInterview(Long id, CustomUserDetails principal) {
        Interview interview = findOrThrow(id);
        assertCanView(interview, principal);
        return toResponse(interview);
    }

    public List<InterviewResponse> getByCandidate(Long candidateId) {
        return interviewRepository.findByCandidateId(candidateId).stream().map(this::toResponse).toList();
    }

    /** Returns interviews scoped to the caller: their own assignments (INTERVIEWER) or bookings (CANDIDATE). */
    public List<InterviewResponse> getMyInterviews(CustomUserDetails principal) {
        User user = principal.getUser();

        if (user.getRole() == Role.INTERVIEWER) {
            return interviewRepository.findByInterviewerId(user.getId()).stream().map(this::toResponse).toList();
        }

        if (user.getRole() == Role.CANDIDATE) {
            Candidate candidate = candidateRepository.findByEmail(user.getEmail())
                    .orElseThrow(() -> new ResourceNotFoundException("No candidate profile linked to this account"));
            return interviewRepository.findByCandidateId(candidate.getId()).stream().map(this::toResponse).toList();
        }

        // HR/ADMIN calling "my interviews" doesn't really apply - return everything scheduled.
        return interviewRepository.findByStatus(InterviewStatus.SCHEDULED).stream().map(this::toResponse).toList();
    }

    private void assertCanView(Interview interview, CustomUserDetails principal) {
        Role role = principal.getUser().getRole();
        if (role == Role.HR || role == Role.ADMIN) {
            return;
        }
        if (role == Role.INTERVIEWER && interview.getInterviewer().getId().equals(principal.getId())) {
            return;
        }
        if (role == Role.CANDIDATE) {
            Candidate candidate = interview.getCandidate();
            if (candidate.getEmail().equalsIgnoreCase(principal.getUsername())) {
                return;
            }
        }
        throw new AccessDeniedException("You do not have permission to view this interview");
    }

    /**
     * The core anti-double-booking guard. Delegates to InterviewRepository.findOverlapping,
     * which checks for any non-cancelled/non-completed interview for the same interviewer
     * whose [start, end) window intersects the requested one.
     */
    private void assertNoOverlap(Long interviewerId, java.time.Instant start, java.time.Instant end, Long excludeInterviewId) {
        List<Interview> overlapping = interviewRepository.findOverlapping(interviewerId, start, end, excludeInterviewId);
        if (!overlapping.isEmpty()) {
            throw new SchedulingConflictException(
                    "Interviewer already has an overlapping interview scheduled in this time window");
        }
    }

    private Interview findOrThrow(Long id) {
        return interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));
    }

    private InterviewResponse toResponse(Interview i) {
        return InterviewResponse.builder()
                .id(i.getId())
                .candidateId(i.getCandidate().getId())
                .candidateName(i.getCandidate().getFullName())
                .interviewerId(i.getInterviewer().getId())
                .interviewerName(i.getInterviewer().getFullName())
                .roundName(i.getRoundName())
                .mode(i.getMode())
                .status(i.getStatus())
                .scheduledStart(i.getScheduledStart())
                .scheduledEnd(i.getScheduledEnd())
                .meetingLink(i.getMeetingLink())
                .location(i.getLocation())
                .feedbackSubmitted(i.getFeedback() != null)
                .build();
    }
}
