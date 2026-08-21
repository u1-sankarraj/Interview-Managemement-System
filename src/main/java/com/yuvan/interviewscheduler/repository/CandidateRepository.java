package com.yuvan.interviewscheduler.repository;

import com.yuvan.interviewscheduler.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    Optional<Candidate> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT c FROM Candidate c WHERE " +
           "LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(c.positionApplied) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    java.util.List<Candidate> search(@Param("keyword") String keyword);
}
