package com.edupulse.attendance.repository;

import com.edupulse.attendance.model.AttendanceRecord;
import com.edupulse.attendance.model.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findByStudentId(Long studentId);

    List<AttendanceRecord> findByStudentIdAndSubjectCode(Long studentId, String subjectCode);

    List<AttendanceRecord> findBySubjectCodeAndDate(String subjectCode, LocalDate date);

    long countByStudentIdAndSubjectCode(Long studentId, String subjectCode);

    long countByStudentIdAndSubjectCodeAndStatus(Long studentId, String subjectCode, AttendanceStatus status);
}
