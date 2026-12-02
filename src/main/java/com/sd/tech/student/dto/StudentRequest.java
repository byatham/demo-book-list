package com.sd.tech.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentRequest(

    @JsonProperty("id")
    @NotNull
    @Positive
    Long sourceId,

    @NotBlank
    @Size(max = 150)
    String name,

    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @NotNull
    @Min(1)
    @Max(120)
    Integer age,

    @NotNull
    LocalDate dateOfBirth,

    String course,

    String department,

    @Min(1)
    @Max(10)
    Integer year,

    @DecimalMin("0.00")
    @DecimalMax("4.00")
    BigDecimal gpa,

    String grade,

    String phone,

    String city,

    LocalDate enrollmentDate,

    @NotNull
    Boolean isActive

) {}
