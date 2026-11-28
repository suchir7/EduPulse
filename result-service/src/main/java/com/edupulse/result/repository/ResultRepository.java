package com.edupulse.result.repository;

import com.edupulse.result.model.ResultRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResultRepository extends JpaRepository<ResultRecord, Long> {
    List<ResultRecord> findByStudentId(Long studentId);
    List<ResultRecord> findByStudentIdAndSemester(Long studentId, Integer semester);
}
