package com.edupulse.attendance.service;

import com.edupulse.attendance.client.StudentClient;
import com.edupulse.attendance.dto.AttendancePercentageResponse;
import com.edupulse.attendance.dto.AttendanceRequest;
import com.edupulse.attendance.model.AttendanceRecord;
import com.edupulse.attendance.model.AttendanceStatus;
import com.edupulse.attendance.repository.AttendanceRepository;
import org.springframework.stereotype.Service;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentClient studentClient;

    public AttendanceService(AttendanceRepository attendanceRepository, StudentClient studentClient) {
        this.attendanceRepository = attendanceRepository;
        this.studentClient = studentClient;
    }

    /**
     * Marks attendance for one student on one date/subject.
     * Validates the student actually exists in student-service first -
     * this is the "Attendance -> Student" inter-service call the problem
     * statement asks for. authUser/authRoles are forwarded so student-service
     * sees a valid caller identity.
     */
    public AttendanceRecord markAttendance(AttendanceRequest request, String authUser, String authRoles) {
        // throws FeignException.NotFound (-> 400) if the student doesn't exist
        studentClient.getStudentById(request.getStudentId(), authUser, authRoles);

        AttendanceRecord record = new AttendanceRecord();
        record.setStudentId(request.getStudentId());
        record.setSubjectCode(request.getSubjectCode());
        record.setSubjectName(request.getSubjectName());
        record.setDate(request.getDate());
        record.setStatus(request.getStatus());
        record.setMarkedBy(authUser);
        record.setRemarks(request.getRemarks());
        return attendanceRepository.save(record);
    }

    public AttendancePercentageResponse calculatePercentage(Long studentId, String subjectCode) {
        long total = attendanceRepository.countByStudentIdAndSubjectCode(studentId, subjectCode);
        long present = attendanceRepository.countByStudentIdAndSubjectCodeAndStatus(studentId, subjectCode, AttendanceStatus.PRESENT);
        double percentage = total == 0 ? 0.0 : Math.round((present * 10000.0 / total)) / 100.0;
        return new AttendancePercentageResponse(studentId, subjectCode, total, present, percentage);
    }
}
