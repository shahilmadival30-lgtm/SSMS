package com.ssms.config;

import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.service.GradingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
@Profile("!test")
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final InstitutionRepository institutionRepo;
    private final RoleRepository roleRepo;
    private final UserRepository userRepo;
    private final AcademicYearRepository yearRepo;
    private final DepartmentRepository deptRepo;
    private final CourseRepository courseRepo;
    private final SemesterRepository semRepo;
    private final SubjectRepository subRepo;
    private final SectionRepository secRepo;
    private final ClassroomRepository roomRepo;
    private final GradingRuleRepository gradingRuleRepo;
    private final FacultyRepository facultyRepo;
    private final FacultySubjectRepository facSubRepo;
    private final StudentRepository studentRepo;
    private final ParentRepository parentRepo;
    private final StudentParentRepository spRepo;
    private final EnrollmentRepository enrollRepo;
    private final AttendanceRepository attRepo;
    private final ExaminationRepository examRepo;
    private final ExamSubjectRepository examSubRepo;
    private final MarkRepository markRepo;
    private final ResultRepository resultRepo;
    private final TimetableRepository ttRepo;
    private final FeeStructureRepository feeStructRepo;
    private final ScholarshipRepository scholarshipRepo;
    private final StudentFeeRepository studentFeeRepo;
    private final PaymentRepository paymentRepo;
    private final AssignmentRepository assignRepo;
    private final SubmissionRepository submisRepo;
    private final StudyMaterialRepository matRepo;
    private final AnnouncementRepository annRepo;
    private final NotificationRepository notifRepo;
    private final AcademicCalendarRepository calRepo;
    private final AuditLogRepository auditRepo;
    private final PasswordEncoder encoder;
    private final GradingService gradingService;

    public DemoDataSeeder(InstitutionRepository institutionRepo, RoleRepository roleRepo, UserRepository userRepo,
                          AcademicYearRepository yearRepo, DepartmentRepository deptRepo, CourseRepository courseRepo,
                          SemesterRepository semRepo, SubjectRepository subRepo, SectionRepository secRepo,
                          ClassroomRepository roomRepo, GradingRuleRepository gradingRuleRepo,
                          FacultyRepository facultyRepo, FacultySubjectRepository facSubRepo,
                          StudentRepository studentRepo, ParentRepository parentRepo, StudentParentRepository spRepo,
                          EnrollmentRepository enrollRepo, AttendanceRepository attRepo,
                          ExaminationRepository examRepo, ExamSubjectRepository examSubRepo,
                          MarkRepository markRepo, ResultRepository resultRepo, TimetableRepository ttRepo,
                          FeeStructureRepository feeStructRepo, ScholarshipRepository scholarshipRepo,
                          StudentFeeRepository studentFeeRepo, PaymentRepository paymentRepo,
                          AssignmentRepository assignRepo, SubmissionRepository submisRepo,
                          StudyMaterialRepository matRepo, AnnouncementRepository annRepo,
                          NotificationRepository notifRepo, AcademicCalendarRepository calRepo,
                          AuditLogRepository auditRepo, PasswordEncoder encoder, GradingService gradingService) {
        this.institutionRepo = institutionRepo;
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.yearRepo = yearRepo;
        this.deptRepo = deptRepo;
        this.courseRepo = courseRepo;
        this.semRepo = semRepo;
        this.subRepo = subRepo;
        this.secRepo = secRepo;
        this.roomRepo = roomRepo;
        this.gradingRuleRepo = gradingRuleRepo;
        this.facultyRepo = facultyRepo;
        this.facSubRepo = facSubRepo;
        this.studentRepo = studentRepo;
        this.parentRepo = parentRepo;
        this.spRepo = spRepo;
        this.enrollRepo = enrollRepo;
        this.attRepo = attRepo;
        this.examRepo = examRepo;
        this.examSubRepo = examSubRepo;
        this.markRepo = markRepo;
        this.resultRepo = resultRepo;
        this.ttRepo = ttRepo;
        this.feeStructRepo = feeStructRepo;
        this.scholarshipRepo = scholarshipRepo;
        this.studentFeeRepo = studentFeeRepo;
        this.paymentRepo = paymentRepo;
        this.assignRepo = assignRepo;
        this.submisRepo = submisRepo;
        this.matRepo = matRepo;
        this.annRepo = annRepo;
        this.notifRepo = notifRepo;
        this.calRepo = calRepo;
        this.auditRepo = auditRepo;
        this.encoder = encoder;
        this.gradingService = gradingService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (institutionRepo.count() > 0) {
            return;
        }
        log.info("Seeding initial Smart Student Management System institutional dataset...");

        // 1. Institution
        Institution inst = new Institution();
        inst.setCode("SAIT");
        inst.setName("St. Aurelia Institute of Technology");
        inst.setShortName("SAIT");
        inst.setEmail("registrar@sait.edu");
        inst.setPhone("+91 80 4123 5600");
        inst.setWebsite("https://sait.edu");
        inst.setAddress("14 Academic Avenue, Tech Park District");
        inst.setCity("Bengaluru");
        inst.setState("Karnataka");
        inst.setCountry("India");
        inst.setPostalCode("560001");
        inst.setEstablishedYear(2004);
        inst.setAccreditation("NAAC A+ | NBA");
        inst = institutionRepo.save(inst);

        // 2. Grading Rules
        seedGrade(inst, "O", "90", "100", "10", "Outstanding", true);
        seedGrade(inst, "A+", "80", "89.99", "9", "Excellent", true);
        seedGrade(inst, "A", "70", "79.99", "8", "Very Good", true);
        seedGrade(inst, "B+", "60", "69.99", "7", "Good", true);
        seedGrade(inst, "B", "50", "59.99", "6", "Above Average", true);
        seedGrade(inst, "C", "40", "49.99", "5", "Pass", true);
        seedGrade(inst, "F", "0", "39.99", "0", "Fail", false);

        // 3. Academic Year
        AcademicYear ay = new AcademicYear();
        ay.setInstitution(inst);
        ay.setName("2026-2027");
        ay.setStartDate(LocalDate.of(2026, 8, 1));
        ay.setEndDate(LocalDate.of(2027, 5, 31));
        ay.setCurrent(true);
        ay = yearRepo.save(ay);

        // 4. Platform & Institutional Users (all 7 roles)
        User superAdmin = createUser(null, "superadmin", "superadmin@ssms.edu", "SuperAdmin@123", "Aarav", "Menon", "SUPER_ADMIN");
        User admin = createUser(inst, "admin", "admin@sait.edu", "Admin@123", "Priya", "Nair", "ADMIN");
        User principal = createUser(inst, "principal", "principal@sait.edu", "Principal@123", "Dr. Rajesh", "Kulkarni", "PRINCIPAL");
        User hodUser = createUser(inst, "hod.cse", "hod.cse@sait.edu", "Hod@12345", "Dr. Meera", "Deshmukh", "HOD");
        User teacherUser1 = createUser(inst, "teacher.cs", "teacher@sait.edu", "Teacher@123", "Vikram", "Rao", "TEACHER");
        User teacherUser2 = createUser(inst, "teacher.ece", "ananya.verma@sait.edu", "Teacher@123", "Ananya", "Verma", "TEACHER");
        User studentUser1 = createUser(inst, "student1", "student@sait.edu", "Student@123", "Rohan", "Sharma", "STUDENT");
        User studentUser2 = createUser(inst, "student2", "diya.patel@sait.edu", "Student@123", "Diya", "Patel", "STUDENT");
        User studentUser3 = createUser(inst, "student3", "kabir.singh@sait.edu", "Student@123", "Kabir", "Singh", "STUDENT");
        User studentUser4 = createUser(inst, "student4", "isha.reddy@sait.edu", "Student@123", "Isha", "Reddy", "STUDENT");
        User parentUser = createUser(inst, "parent1", "parent@sait.edu", "Parent@123", "Suresh", "Sharma", "PARENT");

        // 5. Departments
        Department cse = createDept(inst, "CSE", "Computer Science & Engineering", "Block A", "cse@sait.edu", hodUser);
        Department ece = createDept(inst, "ECE", "Electronics & Communication", "Block B", "ece@sait.edu", null);
        Department mech = createDept(inst, "ME", "Mechanical Engineering", "Block C", "me@sait.edu", null);
        Department mba = createDept(inst, "MBA", "School of Management", "Block D", "mba@sait.edu", null);

        // 6. Courses & Semesters
        Course btechCs = createCourse(inst, cse, "BTECH-CS", "B.Tech Computer Science", "UNDERGRADUATE", 4, 8);
        Course btechEce = createCourse(inst, ece, "BTECH-ECE", "B.Tech Electronics", "UNDERGRADUATE", 4, 8);
        createCourse(inst, mba, "MBA-GEN", "Master of Business Administration", "POSTGRADUATE", 2, 4);

        List<Semester> csSems = createSemesters(btechCs, ay, 8);
        List<Semester> eceSems = createSemesters(btechEce, ay, 8);
        Semester csSem3 = csSems.get(2);
        Semester eceSem3 = eceSems.get(2);

        // 7. Subjects
        Subject dsa = createSubject(inst, cse, btechCs, csSem3, "CS301", "Data Structures & Algorithms", "4.0", "THEORY");
        Subject dbms = createSubject(inst, cse, btechCs, csSem3, "CS302", "Database Management Systems", "4.0", "THEORY");
        Subject os = createSubject(inst, cse, btechCs, csSem3, "CS303", "Operating Systems", "3.0", "THEORY");
        Subject dsaLab = createSubject(inst, cse, btechCs, csSem3, "CS304L", "Algorithms Laboratory", "2.0", "PRACTICAL");
        Subject signals = createSubject(inst, ece, btechEce, eceSem3, "EC301", "Signals & Systems", "4.0", "THEORY");

        // 8. Sections & Classrooms
        Section csSecA = createSection(inst, btechCs, csSem3, "A", 60, teacherUser1);
        Section eceSecA = createSection(inst, btechEce, eceSem3, "A", 60, teacherUser2);
        Classroom r101 = createRoom(inst, "A-101", "Block A", "1st", 65, "LECTURE_HALL");
        Classroom r102 = createRoom(inst, "A-102", "Block A", "1st", 65, "LECTURE_HALL");
        Classroom lab1 = createRoom(inst, "CS-LAB-1", "Block A", "2nd", 40, "LAB");
        Classroom r201 = createRoom(inst, "B-201", "Block B", "2nd", 60, "LECTURE_HALL");

        // 9. Faculty
        Faculty fHod = createFaculty(inst, hodUser, cse, "SAIT-FAC-0001", "Professor & HOD", "Ph.D. Computer Science", "Distributed Systems", 16);
        Faculty f1 = createFaculty(inst, teacherUser1, cse, "SAIT-FAC-0002", "Associate Professor", "Ph.D. Algorithms", "Data Science & AI", 10);
        Faculty f2 = createFaculty(inst, teacherUser2, ece, "SAIT-FAC-0003", "Assistant Professor", "M.Tech Signal Processing", "VLSI & IoT", 6);
        assignFacSub(f1, dsa, csSecA, ay);
        assignFacSub(fHod, dbms, csSecA, ay);
        assignFacSub(f1, os, csSecA, ay);
        assignFacSub(f1, dsaLab, csSecA, ay);
        assignFacSub(f2, signals, eceSecA, ay);

        // 10. Students & Parent Link
        Student s1 = createStudent(inst, studentUser1, cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0001", "ADM202600001", "Suresh Sharma", "+91 98450 11223", "Bengaluru");
        Student s2 = createStudent(inst, studentUser2, cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0002", "ADM202600002", "Kiran Patel", "+91 98450 22334", "Ahmedabad");
        Student s3 = createStudent(inst, studentUser3, cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0003", "ADM202600003", "Harpreet Singh", "+91 98450 33445", "Chandigarh");
        Student s4 = createStudent(inst, studentUser4, ece, btechEce, eceSem3, eceSecA, ay, "SAIT-STU-2026-0004", "ADM202600004", "Venkat Reddy", "+91 98450 44556", "Hyderabad");

        Parent p1 = new Parent();
        p1.setInstitution(inst);
        p1.setUser(parentUser);
        p1.setOccupation("Chartered Accountant");
        p1.setCity("Bengaluru");
        p1.setState("Karnataka");
        p1 = parentRepo.save(p1);

        StudentParent sp = new StudentParent();
        sp.setStudent(s1);
        sp.setParent(p1);
        sp.setRelationship("FATHER");
        sp.setPrimary(true);
        spRepo.save(sp);

        // 11. Attendance (12 recent sessions per CS student)
        List<Subject> csSubs = List.of(dsa, dbms, os);
        LocalDate base = LocalDate.now().minusDays(14);
        for (int d = 0; d < 12; d++) {
            LocalDate dt = base.plusDays(d);
            Subject sub = csSubs.get(d % csSubs.size());
            markAtt(inst, s1, sub, csSecA, f1, dt, (d == 4) ? "ABSENT" : "PRESENT", teacherUser1);
            markAtt(inst, s2, sub, csSecA, f1, dt, "PRESENT", teacherUser1);
            markAtt(inst, s3, sub, csSecA, f1, dt, (d % 3 == 0) ? "ABSENT" : "PRESENT", teacherUser1);
        }
        for (int d = 0; d < 8; d++) {
            markAtt(inst, s4, signals, eceSecA, f2, base.plusDays(d), (d == 2) ? "LEAVE" : "PRESENT", teacherUser2);
        }

        // 12. Examination, Marks & Published Results
        Examination exam = new Examination();
        exam.setInstitution(inst);
        exam.setAcademicYear(ay);
        exam.setCourse(btechCs);
        exam.setSemester(csSem3);
        exam.setName("Mid-Semester Examination — Fall 2026");
        exam.setExamType("SEMESTER");
        exam.setStartDate(LocalDate.now().minusDays(20));
        exam.setEndDate(LocalDate.now().minusDays(15));
        exam.setStatus("PUBLISHED");
        exam.setPublishedAt(Instant.now());
        exam = examRepo.save(exam);

        ExamSubject es1 = createExamSub(exam, dsa, LocalDate.now().minusDays(20), "A-101");
        ExamSubject es2 = createExamSub(exam, dbms, LocalDate.now().minusDays(18), "A-102");
        ExamSubject es3 = createExamSub(exam, os, LocalDate.now().minusDays(16), "A-101");

        seedStudentMarksAndResult(inst, exam, s1, csSem3, List.of(es1, es2, es3),
                List.of(new int[]{34, 48, 9}, new int[]{36, 50, 10}, new int[]{30, 44, 8}), teacherUser1);
        seedStudentMarksAndResult(inst, exam, s2, csSem3, List.of(es1, es2, es3),
                List.of(new int[]{38, 54, 10}, new int[]{37, 52, 9}, new int[]{35, 49, 9}), teacherUser1);
        seedStudentMarksAndResult(inst, exam, s3, csSem3, List.of(es1, es2, es3),
                List.of(new int[]{24, 34, 7}, new int[]{28, 36, 6}, new int[]{22, 30, 6}), teacherUser1);

        // 13. Timetable Slots (conflict-free)
        createSlot(inst, ay, btechCs, csSem3, csSecA, dsa, f1, r101, "MONDAY", "09:00", "10:00");
        createSlot(inst, ay, btechCs, csSem3, csSecA, dbms, fHod, r101, "MONDAY", "10:15", "11:15");
        createSlot(inst, ay, btechCs, csSem3, csSecA, os, f1, r102, "TUESDAY", "09:00", "10:00");
        createSlot(inst, ay, btechCs, csSem3, csSecA, dsaLab, f1, lab1, "WEDNESDAY", "14:00", "16:00");
        createSlot(inst, ay, btechCs, csSem3, csSecA, dbms, fHod, r101, "THURSDAY", "11:30", "12:30");
        createSlot(inst, ay, btechCs, csSem3, csSecA, dsa, f1, r102, "FRIDAY", "09:00", "10:00");
        createSlot(inst, ay, btechEce, eceSem3, eceSecA, signals, f2, r201, "MONDAY", "09:00", "10:00");

        // 14. Fee Structure, Scholarship, Ledgers & Payments
        FeeStructure fsCs = new FeeStructure();
        fsCs.setInstitution(inst);
        fsCs.setCourse(btechCs);
        fsCs.setSemester(csSem3);
        fsCs.setAcademicYear(ay);
        fsCs.setName("B.Tech CS — Semester 3 Tuition & Lab Fee");
        fsCs.setTuitionFee(new BigDecimal("55000.00"));
        fsCs.setExamFee(new BigDecimal("3500.00"));
        fsCs.setLabFee(new BigDecimal("6500.00"));
        fsCs.setOtherFee(new BigDecimal("2500.00"));
        fsCs.setTotalFee(new BigDecimal("67500.00"));
        fsCs.setDueDate(LocalDate.now().plusDays(30));
        fsCs = feeStructRepo.save(fsCs);

        Scholarship merit = new Scholarship();
        merit.setInstitution(inst);
        merit.setName("Academic Merit Scholarship");
        merit.setCode("MERIT-20");
        merit.setDiscountType("PERCENTAGE");
        merit.setDiscountValue(new BigDecimal("20.00"));
        merit.setEligibility("CGPA >= 8.5");
        merit = scholarshipRepo.save(merit);

        createStudentFeeAndPayment(inst, s1, fsCs, null, new BigDecimal("45000.00"), "UPI", "UTR202600019283", admin);
        createStudentFeeAndPayment(inst, s2, fsCs, merit, new BigDecimal("54000.00"), "BANK_TRANSFER", "NEFT2026004412", admin);
        createStudentFeeAndPayment(inst, s3, fsCs, null, BigDecimal.ZERO, null, null, admin);

        // 15. Assignments & Study Materials
        Assignment a1 = new Assignment();
        a1.setInstitution(inst);
        a1.setSubject(dsa);
        a1.setSection(csSecA);
        a1.setFaculty(f1);
        a1.setTitle("Balanced Binary Trees & AVL Rotation Analysis");
        a1.setDescription("Implement AVL insertion/deletion and submit a complexity report with benchmark graphs.");
        a1.setDueDate(Instant.now().plusSeconds(7 * 86400L));
        a1.setMaxMarks(new BigDecimal("20.00"));
        a1 = assignRepo.save(a1);

        Submission sub1 = new Submission();
        sub1.setAssignment(a1);
        sub1.setStudent(s1);
        sub1.setContent("Completed AVL tree implementation with benchmark timings across 10k-500k nodes.");
        sub1.setStatus("GRADED");
        sub1.setMarksObtained(new BigDecimal("18.50"));
        sub1.setFeedback("Well-structured report with accurate asymptotic analysis.");
        sub1.setGradedBy(teacherUser1);
        sub1.setGradedAt(Instant.now());
        submisRepo.save(sub1);

        StudyMaterial sm1 = new StudyMaterial();
        sm1.setInstitution(inst);
        sm1.setSubject(dbms);
        sm1.setSemester(csSem3);
        sm1.setUploadedBy(hodUser);
        sm1.setTitle("Normalization & BCNF Worked Examples");
        sm1.setDescription("Lecture notes covering 1NF through BCNF with decomposition proofs.");
        sm1.setMaterialType("PDF");
        sm1.setFileName("dbms-normalization-notes.pdf");
        sm1.setFileSizeBytes(245760L);
        matRepo.save(sm1);

        // 16. Announcements, Notifications, Calendar, Audit
        Announcement ann1 = new Announcement();
        ann1.setInstitution(inst);
        ann1.setAuthor(principal);
        ann1.setTitle("Semester 3 Final Examination Schedule Published");
        ann1.setContent("Students are advised to verify their hall tickets and subject schedules in the Examinations module. Minimum 75% attendance is required.");
        ann1.setAudience("ALL");
        ann1.setPriority("HIGH");
        ann1.setPinned(true);
        annRepo.save(ann1);

        Announcement ann2 = new Announcement();
        ann2.setInstitution(inst);
        ann2.setDepartment(cse);
        ann2.setAuthor(hodUser);
        ann2.setTitle("CSE Hackathon & Research Symposium Registration Open");
        ann2.setContent("Department teams may register up to 4 members before the end of the month.");
        ann2.setAudience("DEPARTMENT");
        ann2.setPriority("NORMAL");
        annRepo.save(ann2);

        Notification n1 = new Notification();
        n1.setUser(studentUser1);
        n1.setTitle("Exam Result Published");
        n1.setMessage("Your Mid-Semester Examination — Fall 2026 marksheet is now available.");
        n1.setCategory("RESULT");
        n1.setActionUrl("/app/exams");
        notifRepo.save(n1);

        createEvent(inst, "Annual Tech Symposium", "WORKSHOP", LocalDate.now().plusDays(12), LocalDate.now().plusDays(14), principal);
        createEvent(inst, "Semester 3 Final Exams", "EXAM", LocalDate.now().plusDays(28), LocalDate.now().plusDays(38), admin);
        createEvent(inst, "Winter Academic Break", "VACATION", LocalDate.now().plusDays(45), LocalDate.now().plusDays(58), principal);

        AuditLog al = new AuditLog();
        al.setInstitutionId(inst.getId());
        al.setActorUserId(superAdmin.getId());
        al.setActorUsername(superAdmin.getUsername());
        al.setAction("INITIALIZE");
        al.setEntityType("SYSTEM");
        al.setEntityId(String.valueOf(inst.getId()));
        al.setDetails("Initialized St. Aurelia Institute of Technology workspace");
        auditRepo.save(al);

        log.info("Demo dataset seeded successfully.");
    }

    private void seedGrade(Institution inst, String letter, String min, String max, String gp, String desc, boolean pass) {
        GradingRule g = new GradingRule();
        g.setInstitution(inst);
        g.setGradeLetter(letter);
        g.setMinPercentage(new BigDecimal(min));
        g.setMaxPercentage(new BigDecimal(max));
        g.setGradePoint(new BigDecimal(gp));
        g.setDescription(desc);
        g.setPassing(pass);
        gradingRuleRepo.save(g);
    }

    private User createUser(Institution inst, String username, String email, String rawPass, String fn, String ln, String roleName) {
        Role role = roleRepo.findByName(roleName).orElseThrow();
        User u = new User();
        u.setInstitution(inst);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(rawPass));
        u.setFirstName(fn);
        u.setLastName(ln);
        u.setStatus("ACTIVE");
        u.setRoles(Set.of(role));
        return userRepo.save(u);
    }

    private Department createDept(Institution inst, String code, String name, String bldg, String email, User hod) {
        Department d = new Department();
        d.setInstitution(inst);
        d.setCode(code);
        d.setName(name);
        d.setBuilding(bldg);
        d.setEmail(email);
        d.setHodUser(hod);
        return deptRepo.save(d);
    }

    private Course createCourse(Institution inst, Department dept, String code, String name, String type, int yrs, int sems) {
        Course c = new Course();
        c.setInstitution(inst);
        c.setDepartment(dept);
        c.setCode(code);
        c.setName(name);
        c.setDegreeType(type);
        c.setDurationYears(yrs);
        c.setTotalSemesters(sems);
        return courseRepo.save(c);
    }

    private List<Semester> createSemesters(Course c, AcademicYear ay, int count) {
        List<Semester> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Semester s = new Semester();
            s.setCourse(c);
            s.setSemesterNumber(i);
            s.setName("Semester " + i);
            s.setAcademicYear(ay);
            list.add(semRepo.save(s));
        }
        return list;
    }

    private Subject createSubject(Institution inst, Department d, Course c, Semester s, String code, String name, String cr, String type) {
        Subject sub = new Subject();
        sub.setInstitution(inst);
        sub.setDepartment(d);
        sub.setCourse(c);
        sub.setSemester(s);
        sub.setCode(code);
        sub.setName(name);
        sub.setCredits(new BigDecimal(cr));
        sub.setSubjectType(type);
        return subRepo.save(sub);
    }

    private Section createSection(Institution inst, Course c, Semester s, String name, int cap, User advisor) {
        Section sec = new Section();
        sec.setInstitution(inst);
        sec.setCourse(c);
        sec.setSemester(s);
        sec.setName(name);
        sec.setCapacity(cap);
        sec.setClassAdvisor(advisor);
        return secRepo.save(sec);
    }

    private Classroom createRoom(Institution inst, String num, String bldg, String floor, int cap, String type) {
        Classroom r = new Classroom();
        r.setInstitution(inst);
        r.setRoomNumber(num);
        r.setBuilding(bldg);
        r.setFloor(floor);
        r.setCapacity(cap);
        r.setRoomType(type);
        return roomRepo.save(r);
    }

    private Faculty createFaculty(Institution inst, User u, Department d, String code, String desig, String qual, String spec, int exp) {
        Faculty f = new Faculty();
        f.setInstitution(inst);
        f.setUser(u);
        f.setDepartment(d);
        f.setFacultyCode(code);
        f.setDesignation(desig);
        f.setQualification(qual);
        f.setSpecialization(spec);
        f.setExperienceYears(exp);
        f.setDateOfJoining(LocalDate.now().minusYears(Math.max(1, exp / 2)));
        return facultyRepo.save(f);
    }

    private void assignFacSub(Faculty f, Subject s, Section sec, AcademicYear ay) {
        FacultySubject fs = new FacultySubject();
        fs.setFaculty(f);
        fs.setSubject(s);
        fs.setSection(sec);
        fs.setAcademicYear(ay);
        facSubRepo.save(fs);
    }

    private Student createStudent(Institution inst, User u, Department d, Course c, Semester sem, Section sec, AcademicYear ay,
                                  String code, String adm, String guardian, String gPhone, String city) {
        Student s = new Student();
        s.setInstitution(inst);
        s.setUser(u);
        s.setDepartment(d);
        s.setCourse(c);
        s.setSemester(sem);
        s.setSection(sec);
        s.setAcademicYear(ay);
        s.setStudentCode(code);
        s.setAdmissionNumber(adm);
        s.setGuardianName(guardian);
        s.setGuardianPhone(gPhone);
        s.setCity(city);
        s.setState("Karnataka");
        s.setAdmissionDate(LocalDate.now().minusMonths(14));
        s = studentRepo.save(s);

        Enrollment en = new Enrollment();
        en.setStudent(s);
        en.setCourse(c);
        en.setSemester(sem);
        en.setSection(sec);
        en.setAcademicYear(ay);
        enrollRepo.save(en);
        return s;
    }

    private void markAtt(Institution inst, Student s, Subject sub, Section sec, Faculty fac, LocalDate dt, String st, User actor) {
        Attendance a = new Attendance();
        a.setInstitution(inst);
        a.setStudent(s);
        a.setSubject(sub);
        a.setSection(sec);
        a.setFaculty(fac);
        a.setAttendanceDate(dt);
        a.setSessionSlot("SESSION_1");
        a.setStatus(st);
        a.setMarkedBy(actor);
        attRepo.save(a);
    }

    private ExamSubject createExamSub(Examination exam, Subject sub, LocalDate dt, String room) {
        ExamSubject es = new ExamSubject();
        es.setExamination(exam);
        es.setSubject(sub);
        es.setExamDate(dt);
        es.setStartTime(LocalTime.of(9, 30));
        es.setEndTime(LocalTime.of(12, 30));
        es.setRoomNo(room);
        es.setMaxMarks(new BigDecimal("100.00"));
        es.setPassingMarks(new BigDecimal("40.00"));
        return examSubRepo.save(es);
    }

    private void seedStudentMarksAndResult(Institution inst, Examination exam, Student s, Semester sem,
                                           List<ExamSubject> esList, List<int[]> scores, User actor) {
        BigDecimal totalObt = BigDecimal.ZERO;
        BigDecimal totalMax = BigDecimal.ZERO;
        BigDecimal totalCr = BigDecimal.ZERO;
        BigDecimal earnedCr = BigDecimal.ZERO;
        boolean fail = false;
        List<GradingService.CreditGrade> cg = new ArrayList<>();

        for (int i = 0; i < esList.size(); i++) {
            ExamSubject es = esList.get(i);
            int[] sc = scores.get(i);
            BigDecimal obt = BigDecimal.valueOf(sc[0] + sc[1] + sc[2]);
            BigDecimal pct = gradingService.calculatePercentage(obt, es.getMaxMarks());
            GradingService.GradeOutcome out = gradingService.resolveGrade(inst.getId(), pct, false);
            Mark m = new Mark();
            m.setExamination(exam);
            m.setExamSubject(es);
            m.setStudent(s);
            m.setSubject(es.getSubject());
            m.setInternalMarks(BigDecimal.valueOf(sc[0]));
            m.setExternalMarks(BigDecimal.valueOf(sc[1]));
            m.setAssignmentMarks(BigDecimal.valueOf(sc[2]));
            m.setTotalMarks(obt);
            m.setPercentage(pct);
            m.setGrade(out.letter());
            m.setGradePoint(out.gradePoint());
            m.setEnteredBy(actor);
            markRepo.save(m);

            totalObt = totalObt.add(obt);
            totalMax = totalMax.add(es.getMaxMarks());
            totalCr = totalCr.add(es.getSubject().getCredits());
            if (out.passing()) earnedCr = earnedCr.add(es.getSubject().getCredits());
            else fail = true;
            cg.add(new GradingService.CreditGrade(es.getSubject().getCredits(), out.gradePoint()));
        }
        BigDecimal sgpa = gradingService.calculateWeightedGpa(cg);
        Result r = new Result();
        r.setInstitution(inst);
        r.setExamination(exam);
        r.setStudent(s);
        r.setSemester(sem);
        r.setTotalCredits(totalCr);
        r.setEarnedCredits(earnedCr);
        r.setTotalObtained(totalObt);
        r.setTotalMaximum(totalMax);
        r.setPercentage(gradingService.calculatePercentage(totalObt, totalMax));
        r.setSgpa(sgpa);
        r.setCgpa(sgpa);
        r.setResultStatus(fail ? "FAIL" : "PASS");
        r.setPublished(true);
        r.setPublishedAt(Instant.now());
        resultRepo.save(r);
    }

    private void createSlot(Institution inst, AcademicYear ay, Course c, Semester sem, Section sec,
                            Subject sub, Faculty f, Classroom room, String day, String start, String end) {
        Timetable t = new Timetable();
        t.setInstitution(inst);
        t.setAcademicYear(ay);
        t.setCourse(c);
        t.setSemester(sem);
        t.setSection(sec);
        t.setSubject(sub);
        t.setFaculty(f);
        t.setClassroom(room);
        t.setDayOfWeek(day);
        t.setStartTime(LocalTime.parse(start));
        t.setEndTime(LocalTime.parse(end));
        t.setPublished(true);
        ttRepo.save(t);
    }

    private void createStudentFeeAndPayment(Institution inst, Student s, FeeStructure fs, Scholarship sch,
                                            BigDecimal paid, String method, String ref, User actor) {
        BigDecimal gross = fs.getTotalFee();
        BigDecimal concession = sch == null ? BigDecimal.ZERO
                : gross.multiply(sch.getDiscountValue()).divide(BigDecimal.valueOf(100));
        BigDecimal net = gross.subtract(concession);
        StudentFee sf = new StudentFee();
        sf.setInstitution(inst);
        sf.setStudent(s);
        sf.setFeeStructure(fs);
        sf.setScholarship(sch);
        sf.setGrossAmount(gross);
        sf.setConcessionAmount(concession);
        sf.setNetAmount(net);
        sf.setPaidAmount(paid);
        sf.setDueDate(fs.getDueDate());
        sf.setStatus(paid.compareTo(net) >= 0 ? "PAID" : paid.compareTo(BigDecimal.ZERO) > 0 ? "PARTIAL" : "PENDING");
        sf = studentFeeRepo.save(sf);

        if (paid.compareTo(BigDecimal.ZERO) > 0) {
            Payment p = new Payment();
            p.setInstitution(inst);
            p.setStudentFee(sf);
            p.setStudent(s);
            p.setReceiptNumber("RCPT-INIT-" + s.getId());
            p.setAmount(paid);
            p.setPaymentMethod(method);
            p.setTransactionRef(ref);
            p.setVerificationStatus("VERIFIED");
            p.setRecordedBy(actor);
            paymentRepo.save(p);
        }
    }

    private void createEvent(Institution inst, String title, String type, LocalDate s, LocalDate e, User actor) {
        AcademicCalendar ev = new AcademicCalendar();
        ev.setInstitution(inst);
        ev.setTitle(title);
        ev.setEventType(type);
        ev.setStartDate(s);
        ev.setEndDate(e);
        ev.setCreatedBy(actor);
        calRepo.save(ev);
    }
}
