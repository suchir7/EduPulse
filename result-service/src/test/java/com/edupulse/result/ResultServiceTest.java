package com.edupulse.result;

import com.edupulse.result.client.AttendanceClient;
import com.edupulse.result.client.StudentClient;
import com.edupulse.result.dto.AttendancePercentageResponse;
import com.edupulse.result.dto.ResultRequest;
import com.edupulse.result.exception.AttendanceEligibilityException;
import com.edupulse.result.repository.ResultRepository;
import com.edupulse.result.model.ResultRecord;
import com.edupulse.result.service.ResultService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Verifies the attendance-eligibility business rule that ties the three
 * services together: a result cannot be published if attendance is below
 * the configured threshold, unless force-overridden.
 */
@ExtendWith(MockitoExtension.class)
class ResultServiceTest {

    @Mock private ResultRepository resultRepository;
    @Mock private StudentClient studentClient;
    @Mock private AttendanceClient attendanceClient;

    private ResultRequest sampleRequest() {
        ResultRequest req = new ResultRequest();
        req.setStudentId(1L);
        req.setSubjectCode("CS301");
        req.setSubjectName("Service Oriented Architecture");
        req.setSemester(5);
        req.setMarksObtained(85.0);
        req.setMaxMarks(100.0);
        return req;
    }

    private AttendancePercentageResponse attendanceOf(double pct) {
        AttendancePercentageResponse r = new AttendancePercentageResponse();
        r.setPercentage(pct);
        return r;
    }

    @Test
    void publishesWhenAttendanceMeetsThreshold() {
        ResultService service = new ResultService(resultRepository, studentClient, attendanceClient);
        setThreshold(service, 75.0);

        when(attendanceClient.getAttendancePercentage(eq(1L), eq("CS301"), any(), any()))
                .thenReturn(attendanceOf(80.0));
        when(resultRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResultRecord saved = service.publishResult(sampleRequest(), "faculty1", "FACULTY", false);

        assertEquals("A+", saved.getGrade());
        assertEquals("PUBLISHED", saved.getStatus());
    }

    @Test
    void rejectsWhenAttendanceBelowThresholdAndNotOverridden() {
        ResultService service = new ResultService(resultRepository, studentClient, attendanceClient);
        setThreshold(service, 75.0);

        when(attendanceClient.getAttendancePercentage(eq(1L), eq("CS301"), any(), any()))
                .thenReturn(attendanceOf(60.0));

        assertThrows(AttendanceEligibilityException.class,
                () -> service.publishResult(sampleRequest(), "faculty1", "FACULTY", false));
    }

    @Test
    void adminOverrideBypassesAttendanceCheck() {
        ResultService service = new ResultService(resultRepository, studentClient, attendanceClient);
        setThreshold(service, 75.0);

        when(attendanceClient.getAttendancePercentage(eq(1L), eq("CS301"), any(), any()))
                .thenReturn(attendanceOf(50.0));
        when(resultRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResultRecord saved = service.publishResult(sampleRequest(), "admin", "ADMIN", true);

        assertEquals("PUBLISHED_WITH_OVERRIDE", saved.getStatus());
    }

    private void setThreshold(ResultService service, double value) {
        try {
            var field = ResultService.class.getDeclaredField("minAttendancePercentage");
            field.setAccessible(true);
            field.set(service, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
