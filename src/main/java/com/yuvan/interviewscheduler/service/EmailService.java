package com.yuvan.interviewscheduler.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Sends interview/feedback notification emails.
 *
 * All methods are @Async and swallow send failures rather than propagating them: a candidate's
 * interview must still get scheduled even if the SMTP server is unreachable or MAIL_USERNAME /
 * MAIL_PASSWORD aren't configured (e.g. in local dev). Failures are logged, not thrown, so they
 * never roll back the calling transaction (Spring @Async runs on a separate thread anyway, so a
 * thrown exception here could never roll back the caller's transaction regardless - but we still
 * don't want silent thread death either, hence the try/catch + logging).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy 'at' HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final JavaMailSender mailSender;

    @Async
    public void sendInterviewScheduledEmail(String candidateEmail, String candidateName, String interviewerName,
                                             String roundName, java.time.Instant scheduledStart) {
        String subject = "Interview Scheduled: " + roundName;
        String body = String.format(
                "Hi %s,%n%nYour interview round \"%s\" has been scheduled with %s on %s.%n%n" +
                "Please be ready 5 minutes early. Good luck!%n%nRegards,%nInterview Scheduling Team",
                candidateName, roundName, interviewerName, DISPLAY_FORMAT.format(scheduledStart));

        send(candidateEmail, subject, body);
    }

    @Async
    public void sendInterviewCancelledEmail(String candidateEmail, String candidateName, String roundName) {
        String subject = "Interview Cancelled: " + roundName;
        String body = String.format(
                "Hi %s,%n%nYour interview round \"%s\" has been cancelled. Our team will reach out " +
                "regarding next steps if applicable.%n%nRegards,%nInterview Scheduling Team",
                candidateName, roundName);

        send(candidateEmail, subject, body);
    }

    @Async
    public void sendFeedbackSubmittedEmail(String hrNotifyEmail, String candidateName, String roundName, String verdict) {
        String subject = "Feedback Submitted: " + candidateName + " - " + roundName;
        String body = String.format(
                "Feedback has been submitted for %s's \"%s\" round.%n%nVerdict: %s%n%nView details in the dashboard.",
                candidateName, roundName, verdict);

        send(hrNotifyEmail, subject, body);
    }

    private void send(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Notification email sent to {}", to);
        } catch (Exception ex) {
            // Deliberately not rethrown - see class-level note. A misconfigured/unreachable
            // SMTP server must never block the scheduling or feedback workflow.
            log.warn("Failed to send notification email to {}: {}", to, ex.getMessage());
        }
    }
}
