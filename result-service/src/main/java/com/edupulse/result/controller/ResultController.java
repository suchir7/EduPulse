package com.edupulse.result.controller;

import com.edupulse.result.dto.ResultRequest;
import com.edupulse.result.dto.TranscriptResponse;
import com.edupulse.result.model.ResultRecord;
import com.edupulse.result.repository.ResultRepository;
import com.edupulse.result.service.ResultService;
import com.edupulse.result.util.GradeCalculator;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultService resultService;
    private final ResultRepository resultRepository;

    public ResultController(ResultService resultService, ResultRepository resultRepository) {
        this.resultService = resultService;
        this.resultRepository = resultRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<ResultRecord> publish(@Valid @RequestBody ResultRequest request,
                                                 @RequestHeader("X-Auth-User") String authUser,
                                                 @RequestHeader("X-Auth-Roles") String authRoles) {
        ResultRecord saved = resultService.publishResult(request, authUser, authRoles, false);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/force")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResultRecord> publishOverridingEligibility(@Valid @RequestBody ResultRequest request,
                                                                      @RequestHeader("X-Auth-User") String authUser,
                                                                      @RequestHeader("X-Auth-Roles") String authRoles) {
        ResultRecord saved = resultService.publishResult(request, authUser, authRoles, true);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("isAuthenticated()")
    public List<ResultRecord> byStudent(@PathVariable Long studentId) {
        return resultRepository.findByStudentId(studentId);
    }

    @GetMapping("/student/{studentId}/semester/{semester}")
    @PreAuthorize("isAuthenticated()")
    public List<ResultRecord> byStudentAndSemester(@PathVariable Long studentId, @PathVariable Integer semester) {
        return resultRepository.findByStudentIdAndSemester(studentId, semester);
    }

    @GetMapping("/student/{studentId}/transcript")
    @PreAuthorize("isAuthenticated()")
    public TranscriptResponse transcript(@PathVariable Long studentId) {
        List<ResultRecord> results = resultRepository.findByStudentId(studentId);
        double gpa = results.isEmpty() ? 0.0 : results.stream()
                .mapToDouble(r -> GradeCalculator.gradePoint(r.getGrade()))
                .average()
                .orElse(0.0);
        return new TranscriptResponse(studentId, results, Math.round(gpa * 100) / 100.0);
    }
}
