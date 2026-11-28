package com.edupulse.result.dto;

import com.edupulse.result.model.ResultRecord;

import java.util.List;

public class TranscriptResponse {
    private Long studentId;
    private List<ResultRecord> results;
    private double gpa;

    public TranscriptResponse(Long studentId, List<ResultRecord> results, double gpa) {
        this.studentId = studentId;
        this.results = results;
        this.gpa = gpa;
    }

    public Long getStudentId() { return studentId; }
    public List<ResultRecord> getResults() { return results; }
    public double getGpa() { return gpa; }
}
