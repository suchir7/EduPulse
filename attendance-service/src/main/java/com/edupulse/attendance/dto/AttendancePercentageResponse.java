package com.edupulse.attendance.dto;

public class AttendancePercentageResponse {
    private Long studentId;
    private String subjectCode;
    private long totalClasses;
    private long presentCount;
    private double percentage;

    public AttendancePercentageResponse(Long studentId, String subjectCode, long totalClasses, long presentCount, double percentage) {
        this.studentId = studentId;
        this.subjectCode = subjectCode;
        this.totalClasses = totalClasses;
        this.presentCount = presentCount;
        this.percentage = percentage;
    }

    public Long getStudentId() { return studentId; }
    public String getSubjectCode() { return subjectCode; }
    public long getTotalClasses() { return totalClasses; }
    public long getPresentCount() { return presentCount; }
    public double getPercentage() { return percentage; }
}
