package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.candidate.CandidateRequest;
import com.yuvan.interviewscheduler.dto.candidate.CandidateResponse;
import com.yuvan.interviewscheduler.entity.Candidate;
import com.yuvan.interviewscheduler.exception.EmailAlreadyExistsException;
import com.yuvan.interviewscheduler.exception.ResourceNotFoundException;
import com.yuvan.interviewscheduler.repository.CandidateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CandidateService {

    private final CandidateRepository candidateRepository;

    @Transactional
    public CandidateResponse createCandidate(CandidateRequest request) {
        if (candidateRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        Candidate candidate = Candidate.builder()
                .fullName(request.fullName())
                .email(request.email())
                .phone(request.phone())
                .positionApplied(request.positionApplied())
                .currentStage(request.currentStage() != null ? request.currentStage() : "APPLIED")
                .resumeUrl(request.resumeUrl())
                .build();

        return toResponse(candidateRepository.save(candidate));
    }

    @Transactional
    public CandidateResponse updateCandidate(Long id, CandidateRequest request) {
        Candidate candidate = findOrThrow(id);

        // If email is changing, make sure the new one isn't already taken by someone else
        if (!candidate.getEmail().equalsIgnoreCase(request.email())
                && candidateRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        candidate.setFullName(request.fullName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setPositionApplied(request.positionApplied());
        if (request.currentStage() != null) {
            candidate.setCurrentStage(request.currentStage());
        }
        candidate.setResumeUrl(request.resumeUrl());

        return toResponse(candidateRepository.save(candidate));
    }

    @Transactional
    public void deleteCandidate(Long id) {
        Candidate candidate = findOrThrow(id);
        candidateRepository.delete(candidate);
    }

    public CandidateResponse getCandidate(Long id) {
        return toResponse(findOrThrow(id));
    }

    public List<CandidateResponse> listCandidates(String keyword) {
        List<Candidate> candidates = (keyword == null || keyword.isBlank())
                ? candidateRepository.findAll()
                : candidateRepository.search(keyword);

        return candidates.stream().map(this::toResponse).toList();
    }

    private Candidate findOrThrow(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));
    }

    private CandidateResponse toResponse(Candidate c) {
        return CandidateResponse.builder()
                .id(c.getId())
                .fullName(c.getFullName())
                .email(c.getEmail())
                .phone(c.getPhone())
                .positionApplied(c.getPositionApplied())
                .currentStage(c.getCurrentStage())
                .resumeUrl(c.getResumeUrl())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
