package com.yuvan.interviewscheduler.repository;

import com.yuvan.interviewscheduler.entity.Interview;
import com.yuvan.interviewscheduler.enums.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByCandidateId(Long candidateId);

    List<Interview> findByInterviewerId(Long interviewerId);

    List<Interview> findByStatus(InterviewStatus status);

    /**
     * Core conflict-check query: finds any active (non-cancelled) interview for the same
     * interviewer whose time window overlaps [start, end). Used by the scheduling service
     * (Part 3) to reject double-bookings before persisting a new interview.
     */
    @Query("SELECT i FROM Interview i WHERE i.interviewer.id = :interviewerId " +
           "AND i.status NOT IN (com.yuvan.interviewscheduler.enums.InterviewStatus.CANCELLED, " +
           "                     com.yuvan.interviewscheduler.enums.InterviewStatus.COMPLETED) " +
           "AND i.scheduledStart < :end AND i.scheduledEnd > :start " +
           "AND (:excludeInterviewId IS NULL OR i.id <> :excludeInterviewId)")
    List<Interview> findOverlapping(@Param("interviewerId") Long interviewerId,
                                     @Param("start") Instant start,
                                     @Param("end") Instant end,
                                     @Param("excludeInterviewId") Long excludeInterviewId);

    List<Interview> findByScheduledStartBetween(Instant from, Instant to);
}
