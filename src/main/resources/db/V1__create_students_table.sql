CREATE TABLE students (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    age INTEGER NOT NULL,
    date_of_birth DATE NOT NULL,
    course VARCHAR(150),
    department VARCHAR(150),
    academic_year INTEGER,
    gpa NUMERIC(3,2),
    grade VARCHAR(10),
    phone VARCHAR(20),
    city VARCHAR(100),
    enrollment_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--CREATE INDEX idx_students_name ON students(name);
--CREATE INDEX idx_students_department ON students(department);