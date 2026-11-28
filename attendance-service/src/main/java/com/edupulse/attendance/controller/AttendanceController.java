package com.edupulse.attendance.controller;

import com.edupulse.attendance.dto.AttendancePercentageResponse;
import com.edupulse.attendance.dto.AttendanceRequest;
import com.edupulse.attendance.model.AttendanceRecord;
import com.edupulse.attendance.repository.AttendanceRepository;
import com.edupulse.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceRepository attendanceRepository;

    public AttendanceController(AttendanceService attendanceService, AttendanceRepository attendanceRepository) {
        this.attendanceService = attendanceService;
        this.attendanceRepository = attendanceRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<AttendanceRecord> mark(@Valid @RequestBody AttendanceRequest request,
                                                  @RequestHeader("X-Auth-User") String authUser,
                                                  @RequestHeader("X-Auth-Roles") String authRoles) {
        AttendanceRecord saved = attendanceService.markAttendance(request, authUser, authRoles);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("isAuthenticated()")
    public List<AttendanceRecord> byStudent(@PathVariable Long studentId) {
        return attendanceRepository.findByStudentId(studentId);
    }

    @GetMapping("/student/{studentId}/subject/{subjectCode}/percentage")
    @PreAuthorize("isAuthenticated()")
    public AttendancePercentageResponse percentage(@PathVariable Long studentId, @PathVariable String subjectCode) {
        return attendanceService.calculatePercentage(studentId, subjectCode);
    }

    @GetMapping("/subject/{subjectCode}/date/{date}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public List<AttendanceRecord> roster(@PathVariable String subjectCode,
                                          @PathVariable String date) {
        return attendanceRepository.findBySubjectCodeAndDate(subjectCode, LocalDate.parse(date));
    }
}
