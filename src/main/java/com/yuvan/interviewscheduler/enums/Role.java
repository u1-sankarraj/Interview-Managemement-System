package com.yuvan.interviewscheduler.enums;

/**
 * Application roles used for multi-role RBAC (wired to Spring Security in Part 2).
 *
 *  ADMIN        - full access, user management, system config
 *  HR           - creates candidates, schedules interviews, views all feedback
 *  INTERVIEWER  - views assigned interviews, submits feedback/scorecards
 *  CANDIDATE    - views own interview schedule and status only
 */
public enum Role {
    ADMIN,
    HR,
    INTERVIEWER,
    CANDIDATE
}
