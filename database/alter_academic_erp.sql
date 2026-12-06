-- =====================================================================
-- Academic ERP: alter_academic_erp.sql
-- Run 2nd, after create_academic_erp.sql. Adds foreign keys, UNIQUE and
-- CHECK constraints, then indexes on the foreign-key columns.
-- Naming: fk_<table>_<column>, uq_<table>_<column>, chk_<table>_<rule>, idx_<table>_<column>.
-- =====================================================================

-- ------------------------------------------------------------ academics
ALTER TABLE domains
    ADD CONSTRAINT chk_domains_capacity CHECK (capacity > 0);

ALTER TABLE specialisation
    ADD CONSTRAINT uq_specialisation_code UNIQUE (code),
    ADD CONSTRAINT chk_specialisation_credits CHECK (credits_required > 0);

ALTER TABLE grades
    ADD CONSTRAINT uq_grades_letter UNIQUE (letter_grade),
    ADD CONSTRAINT chk_grades_points CHECK (grade_points BETWEEN 0 AND 4);

ALTER TABLE departments
    ADD CONSTRAINT uq_departments_name UNIQUE (name),
    ADD CONSTRAINT chk_departments_capacity CHECK (capacity > 0);

ALTER TABLE employees
    ADD CONSTRAINT uq_employees_email UNIQUE (email),
    ADD CONSTRAINT fk_employees_department FOREIGN KEY (department)
        REFERENCES departments (department_id) ON DELETE SET NULL;

ALTER TABLE courses
    ADD CONSTRAINT uq_courses_code UNIQUE (course_code),
    ADD CONSTRAINT chk_courses_term CHECK (term IN (1, 2)),
    ADD CONSTRAINT chk_courses_credits CHECK (credits > 0),
    ADD CONSTRAINT chk_courses_capacity CHECK (capacity > 0);

ALTER TABLE course_domain
    ADD CONSTRAINT fk_course_domain_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_course_domain_domain FOREIGN KEY (domain_id) REFERENCES domains (domain_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_course_domain UNIQUE (course_id, domain_id);

ALTER TABLE course_prerequisite
    ADD CONSTRAINT fk_course_prerequisite_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_course_prerequisite_prereq FOREIGN KEY (prerequisite) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_course_prerequisite UNIQUE (course_id, prerequisite),
    ADD CONSTRAINT chk_course_prerequisite_self CHECK (course_id <> prerequisite);

ALTER TABLE specialisation_course
    ADD CONSTRAINT fk_specialisation_course_spec FOREIGN KEY (specialisation_id)
        REFERENCES specialisation (specialisation_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_specialisation_course_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_specialisation_course UNIQUE (specialisation_id, course_id);

ALTER TABLE faculty_courses
    ADD CONSTRAINT fk_faculty_courses_faculty FOREIGN KEY (faculty) REFERENCES employees (employee_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_faculty_courses_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_faculty_courses UNIQUE (faculty, course_id);

ALTER TABLE course_schedule
    ADD CONSTRAINT fk_course_schedule_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_course_schedule_day
        CHECK (day IN ('Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday')),
    -- one class per room at a time
    ADD CONSTRAINT uq_course_schedule_slot UNIQUE (day, time, building, room);

-- ------------------------------------------------------------ placement
ALTER TABLE placement
    ADD CONSTRAINT fk_placement_organisation FOREIGN KEY (organisation) REFERENCES organisations (id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_placement_intake CHECK (intake > 0),
    ADD CONSTRAINT chk_placement_minimum_grade CHECK (minimum_grade BETWEEN 0 AND 4);

-- ------------------------------------------------------------ students
ALTER TABLE students
    ADD CONSTRAINT uq_students_roll_number UNIQUE (roll_number),
    ADD CONSTRAINT uq_students_email UNIQUE (email),
    ADD CONSTRAINT fk_students_domain FOREIGN KEY (domain) REFERENCES domains (domain_id),
    ADD CONSTRAINT fk_students_specialisation FOREIGN KEY (specialisation)
        REFERENCES specialisation (specialisation_id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_students_placement FOREIGN KEY (placement_id) REFERENCES placement (id) ON DELETE SET NULL,
    ADD CONSTRAINT chk_students_cgpa CHECK (cgpa BETWEEN 0 AND 4),
    ADD CONSTRAINT chk_students_credits CHECK (total_credits >= 0);

ALTER TABLE student_courses
    ADD CONSTRAINT fk_student_courses_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_student_courses_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_student_courses_grade FOREIGN KEY (grade_id) REFERENCES grades (grade_id),
    ADD CONSTRAINT uq_student_courses UNIQUE (student_id, course_id);

ALTER TABLE course_ta
    ADD CONSTRAINT fk_course_ta_course FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_course_ta_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_course_ta UNIQUE (course_id, student_id);

-- ------------------------------------------------------------ fees
ALTER TABLE bills
    ADD CONSTRAINT chk_bills_amount CHECK (amount > 0),
    ADD CONSTRAINT chk_bills_deadline CHECK (deadline >= bill_date);

ALTER TABLE student_bills
    ADD CONSTRAINT fk_student_bills_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_student_bills_bill FOREIGN KEY (bill_id) REFERENCES bills (id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_student_bills UNIQUE (student_id, bill_id);

ALTER TABLE student_payment
    ADD CONSTRAINT fk_student_payment_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_student_payment_bill FOREIGN KEY (bill_id) REFERENCES bills (id) ON DELETE SET NULL,
    ADD CONSTRAINT chk_student_payment_amount CHECK (amount > 0);

-- ------------------------------------------------------------ staff
ALTER TABLE employee_salary
    ADD CONSTRAINT fk_employee_salary_employee FOREIGN KEY (employee_id) REFERENCES employees (employee_id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_employee_salary_amount CHECK (amount > 0);

-- ------------------------------------------------------------ hostel
ALTER TABLE hostel
    ADD CONSTRAINT fk_hostel_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_hostel_room UNIQUE (name, room_number),   -- one row per room
    ADD CONSTRAINT uq_hostel_student UNIQUE (student_id),       -- one room per student
    ADD CONSTRAINT chk_hostel_floor CHECK (floor >= 0);

ALTER TABLE swap_application
    ADD CONSTRAINT fk_swap_application_applicant FOREIGN KEY (applicant) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_swap_application_recipient FOREIGN KEY (recipient) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_swap_application_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    ADD CONSTRAINT chk_swap_application_self CHECK (applicant <> recipient);

-- ------------------------------------------------------------ organisations and alumni
ALTER TABLE organisations
    ADD CONSTRAINT uq_organisations_name UNIQUE (name);

ALTER TABLE organisation_hr
    ADD CONSTRAINT fk_organisation_hr_organisation FOREIGN KEY (organisation_id) REFERENCES organisations (id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_organisation_hr_email UNIQUE (email);

ALTER TABLE alumni
    ADD CONSTRAINT fk_alumni_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_alumni_student UNIQUE (student_id),
    ADD CONSTRAINT uq_alumni_email UNIQUE (email);

ALTER TABLE alumni_education
    ADD CONSTRAINT fk_alumni_education_alumni FOREIGN KEY (alumni_id) REFERENCES alumni (id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_alumni_education_years CHECK (passing_year IS NULL OR passing_year >= joining_year);

ALTER TABLE alumni_organisation
    ADD CONSTRAINT fk_alumni_organisation_org FOREIGN KEY (organisation) REFERENCES organisations (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_alumni_organisation_alumni FOREIGN KEY (alumni_id) REFERENCES alumni (id) ON DELETE CASCADE,
    ADD CONSTRAINT chk_alumni_organisation_dates CHECK (leaving_date IS NULL OR leaving_date >= joining_date);

-- ------------------------------------------------------------ placement applications
ALTER TABLE placement_student
    ADD CONSTRAINT fk_placement_student_placement FOREIGN KEY (placement_id) REFERENCES placement (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_placement_student_student FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_placement_student UNIQUE (placement_id, student_id);   -- apply once per placement

ALTER TABLE placement_filter
    ADD CONSTRAINT fk_placement_filter_placement FOREIGN KEY (placement_id) REFERENCES placement (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_placement_filter_spec FOREIGN KEY (specialisation)
        REFERENCES specialisation (specialisation_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_placement_filter_domain FOREIGN KEY (domain) REFERENCES domains (domain_id) ON DELETE CASCADE;

-- ------------------------------------------------------------ indexes on foreign keys not already covered by a UNIQUE
CREATE INDEX idx_employees_department        ON employees (department);
CREATE INDEX idx_course_domain_domain        ON course_domain (domain_id);
CREATE INDEX idx_specialisation_course_course ON specialisation_course (course_id);
CREATE INDEX idx_faculty_courses_course      ON faculty_courses (course_id);
CREATE INDEX idx_course_schedule_course      ON course_schedule (course_id);
CREATE INDEX idx_placement_organisation      ON placement (organisation);
CREATE INDEX idx_students_domain             ON students (domain);
CREATE INDEX idx_students_specialisation     ON students (specialisation);
CREATE INDEX idx_student_courses_course      ON student_courses (course_id);
CREATE INDEX idx_course_ta_student           ON course_ta (student_id);
CREATE INDEX idx_student_bills_bill          ON student_bills (bill_id);
CREATE INDEX idx_student_payment_student     ON student_payment (student_id);
CREATE INDEX idx_employee_salary_employee    ON employee_salary (employee_id);
CREATE INDEX idx_swap_application_applicant  ON swap_application (applicant);
CREATE INDEX idx_swap_application_recipient  ON swap_application (recipient);
CREATE INDEX idx_organisation_hr_org         ON organisation_hr (organisation_id);
CREATE INDEX idx_alumni_education_alumni     ON alumni_education (alumni_id);
CREATE INDEX idx_alumni_organisation_alumni  ON alumni_organisation (alumni_id);
CREATE INDEX idx_placement_student_student   ON placement_student (student_id);
CREATE INDEX idx_placement_filter_placement  ON placement_filter (placement_id);
