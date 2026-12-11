
-- ==========================================
-- HACKTRACK
-- V2: Colleges, Departments and Students
-- ==========================================

-- 1. Colleges

CREATE TABLE colleges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    name VARCHAR(200) NOT NULL,
    email VARCHAR(255),
    phone_number VARCHAR(20),
    website VARCHAR(255),

    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100) NOT NULL DEFAULT 'India',
    postal_code VARCHAR(20),

    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),

    verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Departments

CREATE TABLE departments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    college_id UUID NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,

    name VARCHAR(150) NOT NULL,
    code VARCHAR(30),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_department_college_name UNIQUE (college_id, name),
    CONSTRAINT uq_department_id_college UNIQUE (id, college_id)
);

-- 3. College Representatives

CREATE TABLE college_representatives (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    college_id UUID NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,

    designation VARCHAR(100),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_college_representative UNIQUE (college_id, user_id)
);

-- Only one primary representative per college

CREATE UNIQUE INDEX uq_primary_college_representative
ON college_representatives(college_id)
WHERE is_primary = TRUE;

-- 4. Students

CREATE TABLE students (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,

    college_id UUID NOT NULL REFERENCES colleges(id),
    department_id UUID,

    roll_number VARCHAR(50) NOT NULL,
    course VARCHAR(100),
    graduation_year INTEGER,

    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),

    verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_college_roll_number UNIQUE (college_id, roll_number),

    CONSTRAINT fk_student_department_college
        FOREIGN KEY (department_id, college_id)
        REFERENCES departments(id, college_id),

    CONSTRAINT chk_graduation_year
        CHECK (graduation_year IS NULL OR graduation_year BETWEEN 2000 AND 2100)
);

-- 5. Indexes for frequently accessed data

CREATE INDEX idx_departments_college_id
ON departments(college_id);

CREATE INDEX idx_college_representatives_college_id
ON college_representatives(college_id);

CREATE INDEX idx_students_college_id
ON students(college_id);

CREATE INDEX idx_students_department_id
ON students(department_id);

CREATE INDEX idx_students_verification_status
ON students(verification_status);
