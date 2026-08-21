package com.yuvan.interviewscheduler.enums;

/**
 * Lifecycle state machine for an Interview entity.
 *
 * Legal transitions (enforced in the service layer in Part 3):
 *   SCHEDULED -> RESCHEDULED -> SCHEDULED
 *   SCHEDULED -> COMPLETED
 *   SCHEDULED -> CANCELLED
 *   COMPLETED -> (terminal)
 *   CANCELLED -> (terminal)
 */
public enum InterviewStatus {
    SCHEDULED,
    RESCHEDULED,
    COMPLETED,
    CANCELLED,
    NO_SHOW
}
