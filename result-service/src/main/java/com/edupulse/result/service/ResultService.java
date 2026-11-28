package com.edupulse.result.service;

import com.edupulse.result.client.AttendanceClient;
import com.edupulse.result.client.StudentClient;
import com.edupulse.result.dto.AttendancePercentageResponse;
import com.edupulse.result.dto.ResultRequest;
import com.edupulse.result.exception.AttendanceEligibilityException;
import com.edupulse.result.model.ResultRecord;
import com.edupulse.result.repository.ResultRepository;
import com.edupulse.result.util.GradeCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ResultService {

    private final ResultRepository resultRepository;
    private final StudentClient studentClient;
    private final AttendanceClient attendanceClient;

    @Value("${result.min-attendance-percentage:75.0}")
    private double minAttendancePercentage;

    public ResultService(ResultRepository resultRepository, StudentClient studentClient, AttendanceClient attendanceClient) {
        this.resultRepository = resultRepository;
        this.studentClient = studentClient;
        this.attendanceClient = attendanceClient;
    }

    /**
     * Publishes a result for one subject.
     *
     * Inter-service chain (as required by the problem statement,
     * Attendance -> Student -> Result):
     *   1. Ask attendance-service for this student's attendance % in the subject.
     *      attendance-service itself already validated the student against
     *      student-service when the attendance was originally recorded, and
     *      we double-check existence here too via studentClient.
     *   2. If attendance is below the eligibility threshold, refuse to
     *      publish (unless forceOverride=true and the caller is ADMIN -
     *      enforced in the controller).
     *   3. Otherwise compute the grade and persist the result.
     */
    public ResultRecord publishResult(ResultRequest request, String authUser, String authRoles, boolean forceOverride) {
        studentClient.getStudentById(request.getStudentId(), authUser, authRoles);

        AttendancePercentageResponse attendance = attendanceClient.getAttendancePercentage(
                request.getStudentId(), request.getSubjectCode(), authUser, authRoles);

        boolean eligible = attendance.getPercentage() >= minAttendancePercentage;
        if (!eligible && !forceOverride) {
            throw new AttendanceEligibilityException(
                    String.format("Student %d is not eligible for %s: attendance is %.2f%% (minimum required %.2f%%)",
                            request.getStudentId(), request.getSubjectCode(),
                            attendance.getPercentage(), minAttendancePercentage));
        }

        if (request.getMarksObtained() > request.getMaxMarks()) {
            throw new IllegalArgumentException("marksObtained cannot exceed maxMarks");
        }

        double percentage = (request.getMarksObtained() / request.getMaxMarks()) * 100.0;
        String grade = GradeCalculator.gradeFor(percentage);

        ResultRecord record = new ResultRecord();
        record.setStudentId(request.getStudentId());
        record.setSubjectCode(request.getSubjectCode());
        record.setSubjectName(request.getSubjectName());
        record.setSemester(request.getSemester());
        record.setMarksObtained(request.getMarksObtained());
        record.setMaxMarks(request.getMaxMarks());
        record.setGrade(grade);
        record.setStatus(eligible ? "PUBLISHED" : "PUBLISHED_WITH_OVERRIDE");
        record.setPublishedBy(authUser);

        return resultRepository.save(record);
    }
}
