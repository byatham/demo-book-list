package com.sd.tech.student.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sd.tech.student.dto.StudentRequest;
import com.sd.tech.student.dto.StudentResponse;
import com.sd.tech.student.entity.Student;
import com.sd.tech.student.repo.StudentRepository;

import java.util.List;

@Service
public class StudentService {

    private static final Logger log =
            LoggerFactory.getLogger(StudentService.class);

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    // Create single student
    @Transactional
    public StudentResponse saveStudent(StudentRequest request) {

        log.info("Student creation started. Source ID: {}",
                request.sourceId());

		/*
		 * if (studentRepository.existsBySourceId(request.sourceId())) {
		 * log.warn("Duplicate student source ID: {}", request.sourceId());
		 * 
		 * throw new IllegalArgumentException( "Student source ID already exists"); }
		 */

        if (studentRepository.existsByEmail(request.email())) {
            log.warn("Duplicate student email detected");

            throw new IllegalArgumentException(
                    "Student email already exists *** ");
        }

        try {
            // DTO to Entity conversion
            Student student = new Student();

            student.setName(request.name());
            student.setEmail(request.email());
            student.setAge(request.age());
            student.setDateOfBirth(request.dateOfBirth());
            student.setCourse(request.course());
            student.setDepartment(request.department());
            student.setAcademicYear(request.year());
            student.setGpa(request.gpa());
            student.setGrade(request.grade());
            student.setPhone(request.phone());
            student.setCity(request.city());
            student.setEnrollmentDate(request.enrollmentDate());
            student.setActive(request.isActive());

            // Save to PostgreSQL
            Student saved = studentRepository.save(student);

            log.info("Student successfully created. Database ID: {}",
                    saved.getId());

            // Entity to Response DTO conversion
            return convertToResponse(saved);

        } catch (DataIntegrityViolationException ex) {
            log.error("Database constraint violation while saving student",
                    ex);
            throw ex;
        }
    }

    // Bulk student import
    @Transactional
    public List<StudentResponse> saveStudents(
            List<StudentRequest> requests) {

        log.info("Bulk student import started. Count: {}",
                requests.size());

        if (requests.isEmpty()) {
            throw new IllegalArgumentException(
                    "Student list cannot be empty");
        }

        List<Student> students = requests.stream()
                .map(this::convertToEntity)
                .toList();

        List<Student> savedStudents =
                studentRepository.saveAll(students);

        log.info("Bulk student import completed. Saved count: {}",
                savedStudents.size());

        return savedStudents.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get all students
    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {

        log.debug("Fetching all students");

        List<Student> students = studentRepository.findAll();

        log.info("Retrieved {} student records", students.size());

        return students.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get student by ID
    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {

        log.debug("Fetching student. ID: {}", id);

        Student student = studentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student not found with ID: " + id));

        return convertToResponse(student);
    }

    // Delete student
    @Transactional
    public void deleteStudent(Long id) {

        log.info("Student deletion requested. ID: {}", id);

        Student student = studentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student not found with ID: " + id));

        studentRepository.delete(student);

        log.info("Student successfully deleted. ID: {}", id);
    }

    // DTO to Entity conversion
    private Student convertToEntity(StudentRequest request) {

        Student student = new Student();

        student.setName(request.name());
        student.setEmail(request.email());
        student.setAge(request.age());
        student.setDateOfBirth(request.dateOfBirth());
        student.setCourse(request.course());
        student.setDepartment(request.department());
        student.setAcademicYear(request.year());
        student.setGpa(request.gpa());
        student.setGrade(request.grade());
        student.setPhone(request.phone());
        student.setCity(request.city());
        student.setEnrollmentDate(request.enrollmentDate());
        student.setActive(request.isActive());

        return student;
    }

    // Entity to Response DTO conversion
    private StudentResponse convertToResponse(Student student) {

        return new StudentResponse(
                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getAge(),
                student.getDateOfBirth(),
                student.getCourse(),
                student.getDepartment(),
                student.getAcademicYear(),
                student.getGpa(),
                student.getGrade(),
                student.getPhone(),
                student.getCity(),
                student.getEnrollmentDate(),
                student.getActive()
        );
    }
}
