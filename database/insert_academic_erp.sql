-- =====================================================================
-- Academic ERP: insert_academic_erp.sql
-- Run 3rd, after create_academic_erp.sql and alter_academic_erp.sql.
-- Random sample data: every person and company here is fictional.
-- Tables are filled parents first, so ids are 1, 2, 3, ... in insert order;
-- the foreign keys below use those ids.
-- =====================================================================

-- domain_id 1..4
INSERT INTO domains (program, batch, capacity, qualification) VALUES
    ('M.Tech CSE', '2025-27', 120, 'B.Tech / B.E. in CS or IT'),
    ('M.Tech ECE', '2025-27', 60, 'B.Tech / B.E. in ECE or EEE'),
    ('iM.Tech CSE', '2022-27', 150, 'Class XII with Mathematics'),
    ('M.Sc Digital Society', '2025-27', 30, 'Any bachelor degree');

-- specialisation_id 1..5
INSERT INTO specialisation (code, name, description, year, credits_required) VALUES
    ('AIML', 'Artificial Intelligence and Machine Learning', 'Learning systems, deep learning, NLP', 2025, 20),
    ('TSCD', 'Theory and Systems in Computing', 'Algorithms, compilers, distributed systems', 2025, 20),
    ('NC', 'Networking and Communication', 'Wireless, networks, signal processing', 2025, 18),
    ('VLSI', 'VLSI Systems', 'Chip design, embedded systems', 2025, 18),
    ('DS', 'Data Sciences', 'Statistics, data engineering, visualisation', 2025, 20);

-- grade_id 1..9
INSERT INTO grades (letter_grade, grade_points, comment) VALUES
    ('A', 4.0, 'Excellent'),
    ('A-', 3.7, 'Very good'),
    ('B+', 3.4, 'Good'),
    ('B', 3.0, 'Above average'),
    ('B-', 2.7, 'Average'),
    ('C+', 2.4, 'Below average'),
    ('C', 2.0, 'Pass'),
    ('D', 1.6, 'Marginal pass'),
    ('F', 0.0, 'Fail');

-- department_id 1..4
INSERT INTO departments (name, capacity) VALUES
    ('Computer Science', 40),
    ('Electronics and Communication', 25),
    ('Digital Society', 10),
    ('Accounts', 8);

-- employee_id 1..12: 1-10 faculty, 11-12 accounts staff
INSERT INTO employees (first_name, last_name, email, title, photograph_path, department) VALUES
    ('Sneha', 'Das', 'sneha.das@iiitb.example.org', 'Assistant Professor', '/photos/employees/1.jpg', 1),
    ('Harsh', 'Nair', 'harsh.nair@iiitb.example.org', 'Professor', '/photos/employees/2.jpg', 1),
    ('Suresh', 'Mishra', 'suresh.mishra@iiitb.example.org', 'Assistant Professor', '/photos/employees/3.jpg', 1),
    ('Nandini', 'Mishra', 'nandini.mishra@iiitb.example.org', 'Associate Professor', '/photos/employees/4.jpg', 1),
    ('Tanvi', 'Sharma', 'tanvi.sharma@iiitb.example.org', 'Assistant Professor', '/photos/employees/5.jpg', 1),
    ('Ananya', 'Nair', 'ananya.nair@iiitb.example.org', 'Associate Professor', '/photos/employees/6.jpg', 2),
    ('Rohan', 'Pillai', 'rohan.pillai@iiitb.example.org', 'Professor', '/photos/employees/7.jpg', 2),
    ('Nandini', 'Das', 'nandini.das@iiitb.example.org', 'Professor', '/photos/employees/8.jpg', 2),
    ('Lakshmi', 'Kulkarni', 'lakshmi.kulkarni@iiitb.example.org', 'Associate Professor', '/photos/employees/9.jpg', 3),
    ('Karan', 'Verma', 'karan.verma@iiitb.example.org', 'Assistant Professor', '/photos/employees/10.jpg', 3),
    ('Harsh', 'Reddy', 'harsh.reddy@iiitb.example.org', 'Accountant', '/photos/employees/11.jpg', 4),
    ('Shreya', 'Reddy', 'shreya.reddy@iiitb.example.org', 'Accountant', '/photos/employees/12.jpg', 4);

-- course_id 1..12; faculty_courses below links each course to its teacher
INSERT INTO courses (course_code, name, description, year, term, faculty, credits, capacity) VALUES
    ('CS501', 'Algorithms', 'Algorithms: lectures, assignments and a project', 2025, 2, 'Sneha Das', 4, 100),
    ('CS502', 'Machine Learning', 'Machine Learning: lectures, assignments and a project', 2025, 2, 'Sneha Das', 4, 80),
    ('CS503', 'Database Systems', 'Database Systems: lectures, assignments and a project', 2025, 2, 'Harsh Nair', 4, 60),
    ('CS504', 'Deep Learning', 'Deep Learning: lectures, assignments and a project', 2025, 2, 'Harsh Nair', 4, 100),
    ('CS505', 'Compilers', 'Compilers: lectures, assignments and a project', 2025, 2, 'Nandini Mishra', 4, 120),
    ('CS506', 'Distributed Systems', 'Distributed Systems: lectures, assignments and a project', 2025, 1, 'Suresh Mishra', 4, 120),
    ('CS507', 'Natural Language Processing', 'Natural Language Processing: lectures, assignments and a project', 2025, 2, 'Harsh Nair', 4, 60),
    ('EC501', 'Digital Signal Processing', 'Digital Signal Processing: lectures, assignments and a project', 2025, 2, 'Ananya Nair', 4, 120),
    ('EC502', 'Wireless Networks', 'Wireless Networks: lectures, assignments and a project', 2025, 2, 'Rohan Pillai', 4, 100),
    ('EC503', 'VLSI Design', 'VLSI Design: lectures, assignments and a project', 2025, 2, 'Nandini Das', 4, 120),
    ('DS501', 'Statistics for Data Science', 'Statistics for Data Science: lectures, assignments and a project', 2025, 1, 'Tanvi Sharma', 4, 80),
    ('DS502', 'Technology and Society', 'Technology and Society: lectures, assignments and a project', 2025, 1, 'Lakshmi Kulkarni', 4, 60);

-- which domains can take each course
INSERT INTO course_domain (course_id, domain_id) VALUES
    (1, 1),
    (1, 3),
    (2, 1),
    (2, 3),
    (3, 1),
    (3, 3),
    (4, 1),
    (4, 3),
    (5, 1),
    (5, 3),
    (6, 1),
    (6, 3),
    (7, 1),
    (7, 3),
    (8, 2),
    (9, 2),
    (10, 2),
    (11, 1),
    (11, 4),
    (12, 1),
    (12, 4);

-- course needs prerequisite first
INSERT INTO course_prerequisite (course_id, prerequisite, description) VALUES
    (4, 2, 'Machine Learning before Deep Learning'),
    (7, 2, 'Machine Learning before NLP'),
    (5, 1, 'Algorithms before Compilers'),
    (6, 1, 'Algorithms before Distributed Systems'),
    (9, 8, 'DSP before Wireless Networks');

-- courses that count towards a specialisation
INSERT INTO specialisation_course (specialisation_id, course_id) VALUES
    (1, 2),
    (1, 4),
    (1, 7),
    (2, 1),
    (2, 5),
    (2, 6),
    (3, 8),
    (3, 9),
    (4, 10),
    (4, 8),
    (5, 11),
    (5, 3),
    (5, 2);

-- who teaches what
INSERT INTO faculty_courses (faculty, course_id) VALUES
    (1, 1),
    (1, 2),
    (2, 3),
    (2, 4),
    (4, 5),
    (3, 6),
    (2, 7),
    (6, 8),
    (7, 9),
    (8, 10),
    (5, 11),
    (9, 12);

-- two lectures a week per course
INSERT INTO course_schedule (course_id, time, day, room, building) VALUES
    (1, '09:00', 'Friday', 'R201', 'Ramanujan Block'),
    (1, '11:00', 'Thursday', 'R201', 'Ramanujan Block'),
    (2, '09:00', 'Tuesday', 'R201', 'Ramanujan Block'),
    (2, '14:00', 'Thursday', 'R201', 'Ramanujan Block'),
    (3, '16:00', 'Wednesday', 'R201', 'Ramanujan Block'),
    (3, '11:00', 'Thursday', 'R103', 'Ramanujan Block'),
    (4, '09:00', 'Wednesday', 'R101', 'Ramanujan Block'),
    (4, '16:00', 'Tuesday', 'R201', 'Ramanujan Block'),
    (5, '11:00', 'Wednesday', 'R103', 'Ramanujan Block'),
    (5, '16:00', 'Thursday', 'R201', 'Ramanujan Block'),
    (6, '09:00', 'Thursday', 'R103', 'Ramanujan Block'),
    (6, '16:00', 'Wednesday', 'R101', 'Ramanujan Block'),
    (7, '14:00', 'Monday', 'R201', 'Ramanujan Block'),
    (7, '09:00', 'Wednesday', 'R102', 'Ramanujan Block'),
    (8, '09:00', 'Monday', 'R101', 'Ramanujan Block'),
    (8, '09:00', 'Thursday', 'R102', 'Ramanujan Block'),
    (9, '09:00', 'Tuesday', 'R101', 'Ramanujan Block'),
    (9, '14:00', 'Friday', 'R103', 'Ramanujan Block'),
    (10, '09:00', 'Tuesday', 'R103', 'Ramanujan Block'),
    (10, '16:00', 'Friday', 'R102', 'Ramanujan Block'),
    (11, '11:00', 'Friday', 'R201', 'Ramanujan Block'),
    (11, '11:00', 'Friday', 'R103', 'Ramanujan Block'),
    (12, '16:00', 'Monday', 'R102', 'Ramanujan Block'),
    (12, '14:00', 'Tuesday', 'R201', 'Ramanujan Block');

-- id 1..6 (fictional companies)
INSERT INTO organisations (name, address) VALUES
    ('Nimbus Analytics', 'Electronic City, Bengaluru'),
    ('Quantix Systems', 'Whitefield, Bengaluru'),
    ('Silica Semiconductors', 'HITEC City, Hyderabad'),
    ('Brightpath Software', 'Hinjewadi, Pune'),
    ('Orbit Networks', 'Sector 62, Noida'),
    ('Lumen Health AI', 'Koramangala, Bengaluru');

-- id 1..6
INSERT INTO placement (organisation, profile, description, intake, minimum_grade) VALUES
    (1, 'Data Scientist', 'Build forecasting models', 4, 3.0),
    (2, 'Software Engineer', 'Backend services in Java', 6, 2.8),
    (3, 'Design Engineer', 'RTL design and verification', 3, 3.0),
    (4, 'Full Stack Developer', 'React and Spring Boot', 5, 2.5),
    (5, 'Network Engineer', '5G core network', 3, 2.7),
    (6, 'ML Engineer', 'Medical imaging models', 2, 3.3);

-- student_id 1..24; students 1, 6, 11, 17 graduated in 2025 and are placed
INSERT INTO students (roll_number, first_name, last_name, email, photograph_path, cgpa, total_credits, graduation_year, domain, specialisation, placement_id) VALUES
    ('MT2023001', 'Manish', 'Gupta', 'manish.gupta@students.iiitb.example.org', '/photos/students/MT2023001.jpg', 3.77, 40, 2025, 1, 5, 5),
    ('MT2025002', 'Aarav', 'Nair', 'aarav.nair@students.iiitb.example.org', '/photos/students/MT2025002.jpg', 3.78, 16, 2027, 1, 2, NULL),
    ('MT2025003', 'Karan', 'Singh', 'karan.singh@students.iiitb.example.org', '/photos/students/MT2025003.jpg', 2.44, 20, 2027, 1, 1, NULL),
    ('MT2025004', 'Varun', 'Joshi', 'varun.joshi@students.iiitb.example.org', '/photos/students/MT2025004.jpg', 2.91, 16, 2027, 1, 2, NULL),
    ('MT2025005', 'Nandini', 'Pillai', 'nandini.pillai@students.iiitb.example.org', '/photos/students/MT2025005.jpg', 3.36, 16, 2027, 1, 5, NULL),
    ('MT2023006', 'Priya', 'Mishra', 'priya.mishra@students.iiitb.example.org', '/photos/students/MT2023006.jpg', 3.2, 44, 2025, 1, 5, 3),
    ('MT2025007', 'Shreya', 'Pillai', 'shreya.pillai@students.iiitb.example.org', '/photos/students/MT2025007.jpg', 2.76, 24, 2027, 1, 5, NULL),
    ('MT2025008', 'Kabir', 'Hegde', 'kabir.hegde@students.iiitb.example.org', '/photos/students/MT2025008.jpg', 2.45, 24, 2027, 1, 2, NULL),
    ('MT2025009', 'Kavya', 'Iyer', 'kavya.iyer@students.iiitb.example.org', '/photos/students/MT2025009.jpg', 3.24, 16, 2027, 1, 5, NULL),
    ('MT2025010', 'Ravi', 'Patel', 'ravi.patel@students.iiitb.example.org', '/photos/students/MT2025010.jpg', 3.5, 16, 2027, 1, 2, NULL),
    ('MT2023011', 'Vikram', 'Chatterjee', 'vikram.chatterjee@students.iiitb.example.org', '/photos/students/MT2023011.jpg', 3.75, 44, 2025, 2, 3, 3),
    ('MT2025012', 'Vikram', 'Rao', 'vikram.rao@students.iiitb.example.org', '/photos/students/MT2025012.jpg', 3.0, 20, 2027, 2, 3, NULL),
    ('MT2025013', 'Suresh', 'Reddy', 'suresh.reddy@students.iiitb.example.org', '/photos/students/MT2025013.jpg', 2.87, 20, 2027, 2, 4, NULL),
    ('MT2025014', 'Kavya', 'Kulkarni', 'kavya.kulkarni@students.iiitb.example.org', '/photos/students/MT2025014.jpg', 3.17, 20, 2027, 2, 4, NULL),
    ('MT2025015', 'Aditya', 'Pillai', 'aditya.pillai@students.iiitb.example.org', '/photos/students/MT2025015.jpg', 2.9, 20, 2027, 2, 3, NULL),
    ('IMT2022016', 'Ravi', 'Nair', 'ravi.nair@students.iiitb.example.org', '/photos/students/IMT2022016.jpg', 3.63, 20, 2027, 3, 5, NULL),
    ('IMT2022017', 'Rohan', 'Patel', 'rohan.patel@students.iiitb.example.org', '/photos/students/IMT2022017.jpg', 3.0, 36, 2025, 3, 1, 5),
    ('IMT2022018', 'Swati', 'Das', 'swati.das@students.iiitb.example.org', '/photos/students/IMT2022018.jpg', 3.24, 24, 2027, 3, 2, NULL),
    ('IMT2022019', 'Kavya', 'Sharma', 'kavya.sharma@students.iiitb.example.org', '/photos/students/IMT2022019.jpg', 3.71, 20, 2027, 3, 2, NULL),
    ('IMT2022020', 'Pooja', 'Nair', 'pooja.nair@students.iiitb.example.org', '/photos/students/IMT2022020.jpg', 3.51, 24, 2027, 3, 5, NULL),
    ('IMT2022021', 'Pooja', 'Mishra', 'pooja.mishra@students.iiitb.example.org', '/photos/students/IMT2022021.jpg', 3.27, 24, 2027, 3, 2, NULL),
    ('MT2025022', 'Vikram', 'Nair', 'vikram.nair@students.iiitb.example.org', '/photos/students/MT2025022.jpg', 3.61, 16, 2027, 4, NULL, NULL),
    ('MT2025023', 'Deepa', 'Rao', 'deepa.rao@students.iiitb.example.org', '/photos/students/MT2025023.jpg', 2.56, 16, 2027, 4, NULL, NULL),
    ('MT2025024', 'Karan', 'Rao', 'karan.rao@students.iiitb.example.org', '/photos/students/MT2025024.jpg', 3.4, 16, 2027, 4, NULL, NULL);

-- enrolments; grade NULL = not graded yet
INSERT INTO student_courses (student_id, course_id, grade_id, comments) VALUES
    (1, 5, 2, NULL),
    (1, 6, 3, NULL),
    (1, 2, 1, NULL),
    (2, 2, 2, NULL),
    (2, 4, 4, NULL),
    (2, 1, 6, NULL),
    (3, 7, 6, NULL),
    (3, 6, 2, NULL),
    (3, 5, 3, NULL),
    (4, 5, NULL, 'In progress'),
    (4, 6, NULL, 'In progress'),
    (4, 1, 4, NULL),
    (4, 11, 2, NULL),
    (5, 7, 4, NULL),
    (5, 6, 1, NULL),
    (5, 5, NULL, 'In progress'),
    (5, 1, 2, NULL),
    (6, 1, 3, NULL),
    (6, 3, 2, NULL),
    (6, 5, 5, NULL),
    (7, 4, NULL, 'In progress'),
    (7, 7, 1, NULL),
    (7, 6, 5, NULL),
    (7, 2, NULL, 'In progress'),
    (8, 4, 6, NULL),
    (8, 1, 4, NULL),
    (8, 11, 2, NULL),
    (9, 12, NULL, 'In progress'),
    (9, 1, NULL, 'In progress'),
    (9, 6, NULL, 'In progress'),
    (10, 12, NULL, 'In progress'),
    (10, 6, 3, NULL),
    (10, 1, 3, NULL),
    (10, 11, 2, NULL),
    (11, 10, 3, NULL),
    (11, 9, 3, NULL),
    (11, 8, 6, NULL),
    (12, 10, 5, NULL),
    (12, 9, 1, NULL),
    (12, 8, NULL, 'In progress'),
    (13, 8, 3, NULL),
    (13, 10, 2, NULL),
    (13, 9, NULL, 'In progress'),
    (14, 10, 5, NULL),
    (14, 8, 2, NULL),
    (14, 9, NULL, 'In progress'),
    (15, 8, 3, NULL),
    (15, 10, 3, NULL),
    (15, 9, 3, NULL),
    (16, 5, NULL, 'In progress'),
    (16, 3, 1, NULL),
    (16, 6, NULL, 'In progress'),
    (16, 2, 5, NULL),
    (17, 7, 2, NULL),
    (17, 5, 2, NULL),
    (17, 2, 1, NULL),
    (17, 1, NULL, 'In progress'),
    (18, 3, 3, NULL),
    (18, 7, 4, NULL),
    (18, 2, 2, NULL),
    (19, 3, 6, NULL),
    (19, 5, 3, NULL),
    (19, 7, NULL, 'In progress'),
    (19, 1, 6, NULL),
    (20, 1, NULL, 'In progress'),
    (20, 7, 3, NULL),
    (20, 6, 5, NULL),
    (20, 4, 4, NULL),
    (21, 6, 3, NULL),
    (21, 7, NULL, 'In progress'),
    (21, 4, 4, NULL),
    (21, 5, NULL, 'In progress'),
    (22, 12, 6, NULL),
    (22, 11, NULL, 'In progress'),
    (23, 12, 2, NULL),
    (23, 11, 6, NULL),
    (24, 11, 2, NULL),
    (24, 12, 2, NULL);

-- senior students as TAs
INSERT INTO course_ta (course_id, student_id) VALUES
    (1, 1),
    (2, 6),
    (3, 11),
    (8, 17),
    (11, 22);

-- id 1..4
INSERT INTO bills (description, amount, bill_date, deadline) VALUES
    ('Tuition fee, semester 1', 225000.0, '2025-07-15', '2025-08-15'),
    ('Hostel fee, semester 1', 45000.0, '2025-07-15', '2025-08-15'),
    ('Mess advance, semester 1', 30000.0, '2025-07-20', '2025-08-20'),
    ('Library fine', 500.0, '2025-10-01', '2025-10-31');

-- bills raised to each student
INSERT INTO student_bills (student_id, bill_id) VALUES
    (1, 1),
    (1, 2),
    (1, 3),
    (2, 1),
    (2, 2),
    (2, 3),
    (3, 1),
    (3, 2),
    (3, 3),
    (4, 1),
    (4, 2),
    (4, 3),
    (5, 1),
    (5, 2),
    (5, 3),
    (6, 1),
    (6, 2),
    (6, 3),
    (7, 1),
    (7, 2),
    (7, 3),
    (8, 1),
    (8, 2),
    (8, 3),
    (9, 1),
    (9, 2),
    (9, 3),
    (10, 1),
    (10, 2),
    (10, 3),
    (11, 1),
    (11, 2),
    (11, 3),
    (12, 1),
    (12, 2),
    (12, 3),
    (13, 1),
    (13, 2),
    (13, 3),
    (14, 1),
    (14, 2),
    (14, 3),
    (15, 1),
    (15, 2),
    (15, 3),
    (16, 1),
    (16, 2),
    (16, 3),
    (17, 1),
    (17, 2),
    (17, 3),
    (18, 1),
    (18, 2),
    (18, 3),
    (19, 1),
    (19, 2),
    (19, 3),
    (20, 1),
    (20, 2),
    (20, 3),
    (21, 1),
    (21, 2),
    (21, 3),
    (22, 1),
    (22, 2),
    (22, 3),
    (23, 1),
    (23, 2),
    (23, 3),
    (24, 1),
    (24, 2),
    (24, 3),
    (17, 4),
    (13, 4),
    (21, 4);

-- payments made (some bills still unpaid)
INSERT INTO student_payment (student_id, description, amount, payment_date, bill_id) VALUES
    (1, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-03', 1),
    (1, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-28', 2),
    (1, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-07', 3),
    (2, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-06', 1),
    (2, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-19', 2),
    (2, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-05', 3),
    (4, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-02', 1),
    (4, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-29', 2),
    (4, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-31', 3),
    (5, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-28', 1),
    (5, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-16', 2),
    (5, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-12', 3),
    (6, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-26', 1),
    (6, 'Paid: Hostel fee, semester 1', 45000.0, '2025-08-04', 2),
    (6, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-14', 3),
    (7, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-21', 3),
    (8, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-23', 1),
    (8, 'Paid: Hostel fee, semester 1', 45000.0, '2025-08-06', 2),
    (9, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-16', 1),
    (9, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-30', 2),
    (9, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-09', 3),
    (10, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-18', 1),
    (10, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-22', 2),
    (10, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-21', 3),
    (11, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-23', 2),
    (12, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-06', 1),
    (12, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-25', 2),
    (12, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-03', 3),
    (13, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-06', 1),
    (13, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-20', 2),
    (13, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-29', 3),
    (14, 'Paid: Hostel fee, semester 1', 45000.0, '2025-08-02', 2),
    (14, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-28', 3),
    (15, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-31', 3),
    (16, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-26', 1),
    (16, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-24', 2),
    (16, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-31', 3),
    (17, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-31', 2),
    (17, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-05', 3),
    (18, 'Paid: Hostel fee, semester 1', 45000.0, '2025-08-09', 2),
    (18, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-01', 3),
    (19, 'Paid: Tuition fee, semester 1', 225000.0, '2025-08-08', 1),
    (19, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-22', 2),
    (19, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-03', 3),
    (20, 'Paid: Hostel fee, semester 1', 45000.0, '2025-08-05', 2),
    (20, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-11', 3),
    (21, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-25', 1),
    (21, 'Paid: Mess advance, semester 1', 30000.0, '2025-08-06', 3),
    (22, 'Paid: Hostel fee, semester 1', 45000.0, '2025-07-31', 2),
    (22, 'Paid: Mess advance, semester 1', 30000.0, '2025-07-31', 3),
    (23, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-18', 1),
    (24, 'Paid: Tuition fee, semester 1', 225000.0, '2025-07-24', 1);

-- three months of salary
INSERT INTO employee_salary (employee_id, payment_date, amount, description) VALUES
    (1, '2025-09-28', 120000.0, 'Salary for September 2025'),
    (1, '2025-10-28', 120000.0, 'Salary for October 2025'),
    (1, '2025-11-28', 120000.0, 'Salary for November 2025'),
    (2, '2025-09-28', 180000.0, 'Salary for September 2025'),
    (2, '2025-10-28', 180000.0, 'Salary for October 2025'),
    (2, '2025-11-28', 180000.0, 'Salary for November 2025'),
    (3, '2025-09-28', 120000.0, 'Salary for September 2025'),
    (3, '2025-10-28', 120000.0, 'Salary for October 2025'),
    (3, '2025-11-28', 120000.0, 'Salary for November 2025'),
    (4, '2025-09-28', 150000.0, 'Salary for September 2025'),
    (4, '2025-10-28', 150000.0, 'Salary for October 2025'),
    (4, '2025-11-28', 150000.0, 'Salary for November 2025'),
    (5, '2025-09-28', 120000.0, 'Salary for September 2025'),
    (5, '2025-10-28', 120000.0, 'Salary for October 2025'),
    (5, '2025-11-28', 120000.0, 'Salary for November 2025'),
    (6, '2025-09-28', 150000.0, 'Salary for September 2025'),
    (6, '2025-10-28', 150000.0, 'Salary for October 2025'),
    (6, '2025-11-28', 150000.0, 'Salary for November 2025'),
    (7, '2025-09-28', 180000.0, 'Salary for September 2025'),
    (7, '2025-10-28', 180000.0, 'Salary for October 2025'),
    (7, '2025-11-28', 180000.0, 'Salary for November 2025'),
    (8, '2025-09-28', 180000.0, 'Salary for September 2025'),
    (8, '2025-10-28', 180000.0, 'Salary for October 2025'),
    (8, '2025-11-28', 180000.0, 'Salary for November 2025'),
    (9, '2025-09-28', 150000.0, 'Salary for September 2025'),
    (9, '2025-10-28', 150000.0, 'Salary for October 2025'),
    (9, '2025-11-28', 150000.0, 'Salary for November 2025'),
    (10, '2025-09-28', 120000.0, 'Salary for September 2025'),
    (10, '2025-10-28', 120000.0, 'Salary for October 2025'),
    (10, '2025-11-28', 120000.0, 'Salary for November 2025'),
    (11, '2025-09-28', 60000.0, 'Salary for September 2025'),
    (11, '2025-10-28', 60000.0, 'Salary for October 2025'),
    (11, '2025-11-28', 60000.0, 'Salary for November 2025'),
    (12, '2025-09-28', 60000.0, 'Salary for September 2025'),
    (12, '2025-10-28', 60000.0, 'Salary for October 2025'),
    (12, '2025-11-28', 60000.0, 'Salary for November 2025');

-- current students' rooms, then 4 empty rooms
INSERT INTO hostel (name, floor, room_number, student_id) VALUES
    ('Lilavati', 5, 'L514A', 2),
    ('Lilavati', 4, 'L416A', 3),
    ('Lilavati', 4, 'L433A', 4),
    ('Bhaskara', 4, 'B409A', 5),
    ('Bhaskara', 3, 'B326A', 7),
    ('Lilavati', 2, 'L239A', 8),
    ('Lilavati', 2, 'L209A', 9),
    ('Lilavati', 1, 'L118A', 10),
    ('Bhaskara', 2, 'B209A', 12),
    ('Bhaskara', 5, 'B523A', 13),
    ('Lilavati', 4, 'L411A', 14),
    ('Lilavati', 1, 'L112A', 15),
    ('Lilavati', 4, 'L440A', 16),
    ('Bhaskara', 5, 'B502A', 18),
    ('Bhaskara', 2, 'B233A', 19),
    ('Bhaskara', 5, 'B506A', 20),
    ('Bhaskara', 4, 'B410A', 21),
    ('Lilavati', 4, 'L401A', 22),
    ('Lilavati', 1, 'L123A', 23),
    ('Bhaskara', 3, 'B302A', 24),
    ('Lilavati', 5, 'L547A', NULL),
    ('Lilavati', 4, 'L454A', NULL),
    ('Lilavati', 2, 'L248A', NULL),
    ('Lilavati', 4, 'L447A', NULL);

-- room swap applications between students
INSERT INTO swap_application (applicant, recipient, applicant_message, status, recipient_message) VALUES
    (15, 8, 'Want to move to the other block', 'PENDING', NULL),
    (22, 18, 'Looking for a quieter floor', 'ACCEPTED', 'Happy to swap'),
    (21, 10, 'Closer to the lab building', 'REJECTED', 'Sorry, I want to stay'),
    (20, 23, 'Closer to the lab building', 'PENDING', NULL),
    (24, 5, 'Looking for a quieter floor', 'CANCELLED', NULL);

-- one HR contact per organisation
INSERT INTO organisation_hr (first_name, last_name, email, contact_number, organisation_id) VALUES
    ('Ananya', 'Patel', 'ananya.patel@nimbus.example.com', '9311592123', 1),
    ('Deepa', 'Patel', 'deepa.patel@quantix.example.com', '9608244560', 2),
    ('Gaurav', 'Chatterjee', 'gaurav.chatterjee@silica.example.com', '9745721283', 3),
    ('Karan', 'Pillai', 'karan.pillai@brightpath.example.com', '9699085417', 4),
    ('Swati', 'Singh', 'swati.singh@orbit.example.com', '9888144019', 5),
    ('Ishaan', 'Reddy', 'ishaan.reddy@lumen.example.com', '9879169797', 6);

-- id 1..4: the graduated students
INSERT INTO alumni (email, contact_number, student_id) VALUES
    ('manish.gupta@alumni.example.org', '9802520161', 1),
    ('priya.mishra@alumni.example.org', '9284001981', 6),
    ('vikram.chatterjee@alumni.example.org', '9524735736', 11),
    ('rohan.patel@alumni.example.org', '9385607392', 17);

-- bachelor and master degrees
INSERT INTO alumni_education (alumni_id, degree, passing_year, joining_year, college_name, address) VALUES
    (1, 'B.Tech', 2021, 2017, 'BMS College of Engineering', 'Bengaluru'),
    (1, 'M.Tech', 2025, 2023, 'IIIT Bangalore', 'Electronic City, Bengaluru'),
    (2, 'B.Tech', 2021, 2017, 'PES University', 'Bengaluru'),
    (2, 'M.Tech', 2025, 2023, 'IIIT Bangalore', 'Electronic City, Bengaluru'),
    (3, 'B.Tech', 2021, 2017, 'NIT Trichy', 'Tiruchirappalli'),
    (3, 'M.Tech', 2025, 2023, 'IIIT Bangalore', 'Electronic City, Bengaluru'),
    (4, 'B.Tech', 2021, 2017, 'BMS College of Engineering', 'Bengaluru'),
    (4, 'M.Tech', 2025, 2023, 'IIIT Bangalore', 'Electronic City, Bengaluru');

-- where alumni work (leaving_date NULL = still there)
INSERT INTO alumni_organisation (organisation, alumni_id, position, joining_date, leaving_date) VALUES
    (5, 1, 'Network Engineer', '2025-07-01', NULL),
    (3, 2, 'Design Engineer', '2025-07-01', NULL),
    (3, 3, 'Design Engineer', '2025-07-01', NULL),
    (5, 4, 'Network Engineer', '2025-07-01', NULL),
    (4, 2, 'Intern', '2024-05-15', '2024-07-31');

-- applications; acceptance NULL = undecided
INSERT INTO placement_student (placement_id, student_id, cv_application, about, acceptance, comments, date) VALUES
    (5, 1, '/cv/MT2023001.pdf', 'Interested in this role', TRUE, 'Offer accepted', '2025-02-13'),
    (3, 6, '/cv/MT2023006.pdf', 'Interested in this role', TRUE, 'Offer accepted', '2025-02-16'),
    (3, 11, '/cv/MT2023011.pdf', 'Interested in this role', TRUE, 'Offer accepted', '2025-02-17'),
    (5, 17, '/cv/IMT2022017.pdf', 'Interested in this role', TRUE, 'Offer accepted', '2025-02-01'),
    (2, 15, '/cv/MT2025015.pdf', 'Keen to learn and contribute', FALSE, 'Not shortlisted', '2025-03-02'),
    (4, 16, '/cv/IMT2022016.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-02-08'),
    (3, 16, '/cv/IMT2022016.pdf', 'Keen to learn and contribute', FALSE, 'Not shortlisted', '2025-02-28'),
    (5, 24, '/cv/MT2025024.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-02-20'),
    (2, 16, '/cv/IMT2022016.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-03-12'),
    (5, 4, '/cv/MT2025004.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-03-06'),
    (4, 14, '/cv/MT2025014.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-01-26'),
    (4, 13, '/cv/MT2025013.pdf', 'Keen to learn and contribute', NULL, 'Under review', '2025-01-07'),
    (5, 3, '/cv/MT2025003.pdf', 'Keen to learn and contribute', FALSE, 'Not shortlisted', '2025-02-03');

-- who may apply (NULL = any)
INSERT INTO placement_filter (placement_id, specialisation, domain) VALUES
    (1, 1, 1),
    (1, 5, 1),
    (2, NULL, 1),
    (2, NULL, 3),
    (3, 4, 2),
    (4, NULL, NULL),
    (5, 3, 2),
    (6, 1, NULL);
