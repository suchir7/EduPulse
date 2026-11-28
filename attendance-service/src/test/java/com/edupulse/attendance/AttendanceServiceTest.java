package com.edupulse.attendance;

import com.edupulse.attendance.client.StudentClient;
import com.edupulse.attendance.dto.AttendancePercentageResponse;
import com.edupulse.attendance.model.AttendanceStatus;
import com.edupulse.attendance.repository.AttendanceRepository;
import com.edupulse.attendance.service.AttendanceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private StudentClient studentClient;

    @Test
    void calculatesPercentageCorrectly() {
        AttendanceService service = new AttendanceService(attendanceRepository, studentClient);

        when(attendanceRepository.countByStudentIdAndSubjectCode(1L, "CS301")).thenReturn(20L);
        when(attendanceRepository.countByStudentIdAndSubjectCodeAndStatus(1L, "CS301", AttendanceStatus.PRESENT))
                .thenReturn(15L);

        AttendancePercentageResponse response = service.calculatePercentage(1L, "CS301");

        assertEquals(20L, response.getTotalClasses());
        assertEquals(15L, response.getPresentCount());
        assertEquals(75.0, response.getPercentage());
    }

    @Test
    void returnsZeroPercentageWhenNoClassesRecorded() {
        AttendanceService service = new AttendanceService(attendanceRepository, studentClient);

        when(attendanceRepository.countByStudentIdAndSubjectCode(2L, "CS401")).thenReturn(0L);
        when(attendanceRepository.countByStudentIdAndSubjectCodeAndStatus(2L, "CS401", AttendanceStatus.PRESENT))
                .thenReturn(0L);

        AttendancePercentageResponse response = service.calculatePercentage(2L, "CS401");

        assertEquals(0.0, response.getPercentage());
    }
}
