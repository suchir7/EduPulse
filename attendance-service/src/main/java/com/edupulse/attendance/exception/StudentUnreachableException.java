package com.edupulse.attendance.exception;

public class StudentUnreachableException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public StudentUnreachableException(String message) {
        super(message);
    }
}
