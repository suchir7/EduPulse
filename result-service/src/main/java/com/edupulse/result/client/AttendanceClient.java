package com.edupulse.result.client;

import com.edupulse.result.dto.AttendancePercentageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * result-service calls attendance-service, which has already validated the
 * student against student-service - this completes the
 * Attendance -> Student -> Result inter-service chain from the problem
 * statement.
 */
@FeignClient(name = "ATTENDANCE-SERVICE")
public interface AttendanceClient {

    @GetMapping("/attendance/student/{studentId}/subject/{subjectCode}/percentage")
    AttendancePercentageResponse getAttendancePercentage(@PathVariable Long studentId,
                                                          @PathVariable String subjectCode,
                                                          @RequestHeader("X-Auth-User") String authUser,
                                                          @RequestHeader("X-Auth-Roles") String authRoles);
}
