package com.yuvan.interviewscheduler.exception;

public class FeedbackAlreadyExistsException extends RuntimeException {
    public FeedbackAlreadyExistsException(Long interviewId) {
        super("Feedback has already been submitted for interview id: " + interviewId);
    }
}
