package com.edupulse.result.client;

import com.edupulse.result.dto.StudentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "STUDENT-SERVICE")
public interface StudentClient {

    @GetMapping("/students/{id}")
    StudentDto getStudentById(@PathVariable Long id,
                               @RequestHeader("X-Auth-User") String authUser,
                               @RequestHeader("X-Auth-Roles") String authRoles);
}
