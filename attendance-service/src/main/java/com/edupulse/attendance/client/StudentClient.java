package com.edupulse.attendance.client;

import com.edupulse.attendance.dto.StudentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Calls student-service by its Eureka-registered name (STUDENT-SERVICE) -
 * Spring Cloud LoadBalancer picks an instance for us, so if student-service
 * is scaled to N replicas this call is automatically balanced across them.
 *
 * The X-Auth-* headers are forwarded from the *incoming* request (see
 * AttendanceController / AttendanceService) so student-service's own
 * HeaderAuthFilter sees a valid identity, exactly as if the gateway had
 * called it directly.
 */
@FeignClient(name = "STUDENT-SERVICE")
public interface StudentClient {

    @GetMapping("/students/{id}")
    StudentDto getStudentById(@PathVariable Long id,
                               @RequestHeader("X-Auth-User") String authUser,
                               @RequestHeader("X-Auth-Roles") String authRoles);
}
