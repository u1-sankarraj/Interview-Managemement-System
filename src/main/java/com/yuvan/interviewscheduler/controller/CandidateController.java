package com.yuvan.interviewscheduler.controller;

import com.yuvan.interviewscheduler.dto.candidate.CandidateRequest;
import com.yuvan.interviewscheduler.dto.candidate.CandidateResponse;
import com.yuvan.interviewscheduler.service.CandidateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * URL-level role restrictions (POST/PUT/DELETE -> HR,ADMIN; GET -> HR,ADMIN,INTERVIEWER)
 * are enforced centrally in SecurityConfig, so this controller stays focused on request
 * handling rather than repeating authorization logic per method.
 */
@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateService candidateService = new CandidateService();

    @PostMapping
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CandidateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(candidateService.createCandidate(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CandidateResponse> update(@PathVariable Long id, @Valid @RequestBody CandidateRequest request) {
        return ResponseEntity.ok(candidateService.updateCandidate(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        candidateService.deleteCandidate(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CandidateResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(candidateService.getCandidate(id));
    }

    @GetMapping
    public ResponseEntity<List<CandidateResponse>> list(@RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(candidateService.listCandidates(keyword));
    }
}
