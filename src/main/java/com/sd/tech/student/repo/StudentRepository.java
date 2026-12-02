package com.sd.tech.student.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sd.tech.student.entity.Student;

public interface StudentRepository
        extends JpaRepository<Student, Long> {

    boolean existsByEmail(String email);

    //boolean existsBySourceId(Long sourceId);

    List<Student> findByDepartment(String department);

    List<Student> findByActiveTrue();

}
