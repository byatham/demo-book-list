package com.sd.tech.student.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentResponse(

    Long id,
    String name,
    String email,
    Integer age,
    LocalDate dateOfBirth,
    String course,
    String department,
    Integer year,
    BigDecimal gpa,
    String grade,
    String phone,
    String city,
    LocalDate enrollmentDate,
    Boolean isActive

) {}
