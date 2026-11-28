package com.edupulse.student.controller;

import com.edupulse.student.dto.StudentDto;
import com.edupulse.student.exception.StudentNotFoundException;
import com.edupulse.student.model.Student;
import com.edupulse.student.repository.StudentRepository;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentRepository studentRepository;

    public StudentController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Student> create(@Valid @RequestBody StudentDto dto) {
        if (studentRepository.existsByRollNumber(dto.getRollNumber())) {
            throw new IllegalStateException("Roll number already registered: " + dto.getRollNumber());
        }
        Student student = new Student();
        BeanUtils.copyProperties(dto, student, "id");
        Student saved = studentRepository.save(student);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public Page<Student> list(Pageable pageable) {
        return studentRepository.findAll(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public Student getById(@PathVariable Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found: id=" + id));
    }

    @GetMapping("/roll/{rollNumber}")
    @PreAuthorize("isAuthenticated()")
    public Student getByRollNumber(@PathVariable String rollNumber) {
        return studentRepository.findByRollNumber(rollNumber)
                .orElseThrow(() -> new StudentNotFoundException("Student not found: roll=" + rollNumber));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public Student update(@PathVariable Long id, @Valid @RequestBody StudentDto dto) {
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found: id=" + id));
        BeanUtils.copyProperties(dto, existing, "id", "rollNumber", "createdAt");
        return studentRepository.save(existing);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!studentRepository.existsById(id)) {
            throw new StudentNotFoundException("Student not found: id=" + id);
        }
        studentRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
