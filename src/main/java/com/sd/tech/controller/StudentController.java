package com.sd.tech.controller;


import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.sd.tech.student.dto.StudentRequest;
import com.sd.tech.student.dto.StudentResponse;
import com.sd.tech.student.entity.Student;
import com.sd.tech.student.repo.StudentRepository;
import com.sd.tech.student.service.StudentDataLoaderService;
import com.sd.tech.student.service.StudentService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@Validated
public class StudentController {

    private static final Logger log =
            LoggerFactory.getLogger(StudentController.class);

    private final StudentService studentService;
    
    private final StudentDataLoaderService loaderService;
    private final StudentRepository studentRepository;

    public StudentController(StudentService studentService, StudentDataLoaderService loaderService,
    StudentRepository studentRepository) {
        this.studentService = studentService;
        this.loaderService=loaderService;
        this.studentRepository=studentRepository;
    }

    // Save single student
    @PostMapping
    public ResponseEntity<StudentResponse> createStudent(
            @Valid @RequestBody StudentRequest request) {

        log.info("Received student creation request");

        StudentResponse response =
                studentService.saveStudent(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Bulk import
    @PostMapping("/bulk")
    public ResponseEntity<List<StudentResponse>> importStudents(
            @RequestBody List<@Valid StudentRequest> requests) {

        log.info("Received bulk student import request");

        List<StudentResponse> response =
                studentService.saveStudents(requests);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all students
    @GetMapping
    public ResponseEntity<List<StudentResponse>> getAllStudents() throws InterruptedException {

        log.info("Received request to fetch all students");
        Thread.sleep(5000);

        return ResponseEntity.ok(
                studentService.getAllStudents());
    }
    


    @PostMapping("/load")
    public ResponseEntity<Map<String, Object>> loadStudents() {

        int loaded = loaderService.loadStudents();

        return ResponseEntity.ok(Map.of(
                "message", loaded > 0
                        ? "Student data loaded successfully"
                        : "Student data already exists",
                "loadedRecords", loaded,
                "totalRecords", studentRepository.count()
        ));
    }

 
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getCount() {
        return ResponseEntity.ok(Map.of(
                "totalStudents", studentRepository.count()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudent(
            @PathVariable Long id) {

        return studentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
