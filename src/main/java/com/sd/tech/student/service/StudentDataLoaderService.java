package com.sd.tech.student.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sd.tech.student.entity.Student;
import com.sd.tech.student.repo.StudentRepository;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudentDataLoaderService {

    private final StudentRepository studentRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public int loadStudents() {

        long startTime = System.currentTimeMillis();

        log.info("STUDENT_DATA_LOAD_STARTED - Checking existing student records");

        try {
            // Prevent duplicate loading
            long existingCount = studentRepository.count();

            log.info("STUDENT_EXISTING_RECORD_COUNT - count={}", existingCount);

            if (existingCount > 0) {
                log.warn(
                    "STUDENT_DATA_LOAD_SKIPPED - Students already exist. count={}",
                    existingCount
                );
                return 0;
            }

            ClassPathResource resource =
                    new ClassPathResource("data/students_1000.json");

            log.info(
                "STUDENT_JSON_FILE_READ_STARTED - file=data/students_1000.json"
            );

            List<Student> students;

            try (InputStream inputStream = resource.getInputStream()) {

                students = objectMapper.readValue(
                    inputStream,
                    new TypeReference<List<Student>>() {}
                );
            }

            log.info(
                "STUDENT_JSON_FILE_READ_SUCCESS - recordsRead={}",
                students.size()
            );

            // Set default active flag
            long updatedActiveCount = students.stream()
                    .filter(student -> student.getActive() == null)
                    .peek(student -> student.setActive(true))
                    .count();

            log.info(
                "STUDENT_DATA_VALIDATION_COMPLETED - totalRecords={}, activeDefaultsApplied={}",
                students.size(),
                updatedActiveCount
            );

            log.info(
                "STUDENT_DATABASE_SAVE_STARTED - records={}",
                students.size()
            );

            studentRepository.saveAll(students);

            long duration = System.currentTimeMillis() - startTime;

            log.info(
                "STUDENT_DATABASE_SAVE_SUCCESS - recordsSaved={}, durationMs={}",
                students.size(),
                duration
            );

            log.info(
                "STUDENT_DATA_LOAD_COMPLETED - status=SUCCESS, totalRecords={}, durationMs={}",
                students.size(),
                duration
            );

            return students.size();

        } catch (Exception ex) {

            long duration = System.currentTimeMillis() - startTime;

            log.error(
                "STUDENT_DATA_LOAD_FAILED - durationMs={}, error={}",
                duration,
                ex.getMessage(),
                ex
            );

            throw new IllegalStateException(
                "Student data loading failed", ex
            );
        }
    }
}