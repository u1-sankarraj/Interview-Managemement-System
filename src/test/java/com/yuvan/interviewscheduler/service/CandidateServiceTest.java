package com.yuvan.interviewscheduler.service;

import com.yuvan.interviewscheduler.dto.candidate.CandidateRequest;
import com.yuvan.interviewscheduler.dto.candidate.CandidateResponse;
import com.yuvan.interviewscheduler.entity.Candidate;
import com.yuvan.interviewscheduler.exception.EmailAlreadyExistsException;
import com.yuvan.interviewscheduler.exception.ResourceNotFoundException;
import com.yuvan.interviewscheduler.repository.CandidateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock private CandidateRepository candidateRepository;

    @InjectMocks
    private CandidateService candidateService;

    @Test
    void createCandidate_succeeds_whenEmailIsUnique() {
        CandidateRequest request = new CandidateRequest(
                "Arun Kumar", "arun@candidate.com", "9876543210", "Backend Developer", null, null);

        when(candidateRepository.existsByEmail("arun@candidate.com")).thenReturn(false);
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CandidateResponse response = candidateService.createCandidate(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getCurrentStage()).isEqualTo("APPLIED"); // default when none provided
    }

    @Test
    void createCandidate_throwsEmailAlreadyExists_whenDuplicate() {
        CandidateRequest request = new CandidateRequest(
                "Arun Kumar", "arun@candidate.com", null, "Backend Developer", null, null);

        when(candidateRepository.existsByEmail("arun@candidate.com")).thenReturn(true);

        assertThatThrownBy(() -> candidateService.createCandidate(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void getCandidate_throwsResourceNotFound_whenMissing() {
        when(candidateRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> candidateService.getCandidate(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listCandidates_delegatesToSearch_whenKeywordProvided() {
        when(candidateRepository.search("backend")).thenReturn(List.of());

        candidateService.listCandidates("backend");

        verify(candidateRepository).search("backend");
        verify(candidateRepository, never()).findAll();
    }

    @Test
    void listCandidates_returnsAll_whenKeywordIsBlank() {
        when(candidateRepository.findAll()).thenReturn(List.of());

        candidateService.listCandidates("  ");

        verify(candidateRepository).findAll();
        verify(candidateRepository, never()).search(any());
    }
}
