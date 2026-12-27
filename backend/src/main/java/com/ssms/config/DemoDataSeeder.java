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
    private final MessageRepository messageRepo;
    private final FacultyAttendanceRepository facAttRepo;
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
                          NotificationRepository notifRepo, MessageRepository messageRepo,
                          FacultyAttendanceRepository facAttRepo, AcademicCalendarRepository calRepo,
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
        this.messageRepo = messageRepo;
        this.facAttRepo = facAttRepo;
        this.calRepo = calRepo;
        this.auditRepo = auditRepo;
        this.encoder = encoder;
        this.gradingService = gradingService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (institutionRepo.count() > 0) {
            enrichExistingRecords();
            return;
        }
        log.info("Seeding initial EduTrack institutional dataset...");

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
        createDept(inst, "ME", "Mechanical Engineering", "Block C", "me@sait.edu", null);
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
        enrichExistingRecords();
    }

    /**
     * Idempotently enriches seeded accounts with person-specific profile details,
     * faculty attendance, assignments/submissions, study materials, ECE fee & exam
     * records, notifications, and messages. Safe to run on existing databases
     * (including Supabase) without modifying or duplicating existing records.
     */
    private void enrichExistingRecords() {
        Optional<Institution> instOpt = institutionRepo.findByDeletedFalseOrderByNameAsc().stream()
                .filter(i -> "SAIT".equalsIgnoreCase(i.getCode()))
                .findFirst()
                .or(() -> institutionRepo.findByDeletedFalseOrderByNameAsc().stream().findFirst());
        if (instOpt.isEmpty()) {
            return;
        }
        Institution inst = instOpt.get();
        int enriched = 0;

        // 1. User contact numbers
        enriched += setPhoneIfBlank("superadmin@ssms.edu", "+91 98450 00001");
        enriched += setPhoneIfBlank("principal@sait.edu", "+91 98450 10000");
        enriched += setPhoneIfBlank("admin@sait.edu", "+91 98450 10001");
        enriched += setPhoneIfBlank("hod.cse@sait.edu", "+91 98450 10002");
        enriched += setPhoneIfBlank("teacher@sait.edu", "+91 98450 10003");
        enriched += setPhoneIfBlank("ananya.verma@sait.edu", "+91 98450 10004");
        enriched += setPhoneIfBlank("student@sait.edu", "+91 98450 20001");
        enriched += setPhoneIfBlank("diya.patel@sait.edu", "+91 98450 20002");
        enriched += setPhoneIfBlank("kabir.singh@sait.edu", "+91 98450 20003");
        enriched += setPhoneIfBlank("isha.reddy@sait.edu", "+91 98450 20004");
        enriched += setPhoneIfBlank("parent@sait.edu", "+91 98450 11223");

        User admin = userRepo.findByEmailIgnoreCaseAndDeletedFalse("admin@sait.edu").orElse(null);
        User principal = userRepo.findByEmailIgnoreCaseAndDeletedFalse("principal@sait.edu").orElse(null);
        User hodUser = userRepo.findByEmailIgnoreCaseAndDeletedFalse("hod.cse@sait.edu").orElse(null);
        User teacherUser1 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("teacher@sait.edu").orElse(null);
        User teacherUser2 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("ananya.verma@sait.edu").orElse(null);
        User studentUser1 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("student@sait.edu").orElse(null);
        User studentUser2 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("diya.patel@sait.edu").orElse(null);
        User studentUser3 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("kabir.singh@sait.edu").orElse(null);
        User studentUser4 = userRepo.findByEmailIgnoreCaseAndDeletedFalse("isha.reddy@sait.edu").orElse(null);

        // 2. Faculty personal details
        Faculty fHod = enrichFaculty(hodUser, LocalDate.of(1979, 4, 12), "FEMALE", "B+",
                "22 Indiranagar 100 Feet Road", "Bengaluru", "Karnataka", "+91 98450 77001");
        Faculty f1 = enrichFaculty(teacherUser1, LocalDate.of(1986, 9, 24), "MALE", "O+",
                "88 Koramangala 4th Block", "Bengaluru", "Karnataka", "+91 98450 77002");
        Faculty f2 = enrichFaculty(teacherUser2, LocalDate.of(1991, 2, 17), "FEMALE", "A+",
                "15 HSR Layout Sector 2", "Bengaluru", "Karnataka", "+91 98450 77003");
        if (fHod != null) enriched++;
        if (f1 != null) enriched++;
        if (f2 != null) enriched++;

        // 3. Faculty attendance (5 recent days if missing)
        User attMarker = admin != null ? admin : principal;
        if (fHod != null) enriched += seedFacultyAttendance(inst, fHod, attMarker, 2, "LEAVE", "Attended IEEE symposium");
        if (f1 != null) enriched += seedFacultyAttendance(inst, f1, attMarker, -1, null, null);
        if (f2 != null) enriched += seedFacultyAttendance(inst, f2, attMarker, 3, "LEAVE", "Personal leave approved");

        // 4. Student personal, guardian & academic details
        Student s1 = enrichStudent(studentUser1, "CS26001", LocalDate.of(2006, 3, 14), "MALE", "B+",
                "Indian", "General", "suresh.sharma@example.com", "FATHER",
                "42 Jayanagar 3rd Block", "Bengaluru", "Karnataka", "560011", "CBSE Class XII — 92.4%");
        Student s2 = enrichStudent(studentUser2, "CS26002", LocalDate.of(2006, 7, 29), "FEMALE", "A+",
                "Indian", "General", "kiran.patel@example.com", "FATHER",
                "19 Navrangpura Residency", "Ahmedabad", "Gujarat", "380009", "CBSE Class XII — 95.8%");
        Student s3 = enrichStudent(studentUser3, "CS26003", LocalDate.of(2005, 11, 8), "MALE", "O+",
                "Indian", "OBC", "harpreet.singh@example.com", "FATHER",
                "77 Sector 17 Plaza Enclave", "Chandigarh", "Punjab", "160017", "ISC Class XII — 84.6%");
        Student s4 = enrichStudent(studentUser4, "EC26001", LocalDate.of(2006, 1, 21), "FEMALE", "AB+",
                "Indian", "General", "venkat.reddy@example.com", "FATHER",
                "108 Banjara Hills Road 12", "Hyderabad", "Telangana", "500034", "TSBIE Intermediate — 93.2%");

        // 5. Look up core subjects & sections for assignments/materials/ECE data
        Map<String, Subject> subjectsByCode = new HashMap<>();
        subRepo.findByInstitutionIdAndDeletedFalseOrderByCodeAsc(inst.getId())
                .forEach(sub -> subjectsByCode.put(sub.getCode(), sub));
        Subject dsa = subjectsByCode.get("CS301");
        Subject dbms = subjectsByCode.get("CS302");
        Subject os = subjectsByCode.get("CS303");
        Subject dsaLab = subjectsByCode.get("CS304L");
        Subject signals = subjectsByCode.get("EC301");
        Section csSecA = s1 != null ? s1.getSection() : null;
        Section eceSecA = s4 != null ? s4.getSection() : null;

        // 6. Extra Assignments & Submissions (idempotent by title)
        List<Assignment> existingAssigns = assignRepo.findByInstitutionIdOrderByDueDateDesc(inst.getId());
        Assignment avlAssign = existingAssigns.stream()
                .filter(a -> a.getTitle().startsWith("Balanced Binary Trees"))
                .findFirst().orElse(null);
        if (avlAssign != null) {
            enriched += ensureSubmission(avlAssign, s2, "Implemented self-balancing AVL tree with full rotation unit tests and chart analysis.",
                    "GRADED", new BigDecimal("19.50"), "Excellent benchmarking and clean documentation.", teacherUser1);
            enriched += ensureSubmission(avlAssign, s3, "Uploaded AVL insertion logic and rotation diagram; deletion tests in progress.",
                    "SUBMITTED", null, null, null);
        }

        Assignment dbmsAssign = ensureAssignment(existingAssigns, inst, dbms, csSecA, fHod,
                "ER Diagram & Normalized Schema Design",
                "Design an ER diagram for a hospital or library system and normalize relations through BCNF.",
                Instant.now().plusSeconds(5 * 86400L), new BigDecimal("25.00"));
        if (dbmsAssign != null) {
            enriched += ensureSubmission(dbmsAssign, s1, "Submitted ER diagram with functional dependencies and 3NF/BCNF decomposition steps.",
                    "GRADED", new BigDecimal("23.00"), "Strong schema normalization and clear cardinality labels.", hodUser);
            enriched += ensureSubmission(dbmsAssign, s2, "Completed full university library ER schema with lossless join verification.",
                    "SUBMITTED", null, null, null);
        }

        Assignment osAssign = ensureAssignment(existingAssigns, inst, os, csSecA, f1,
                "CPU Scheduling Algorithm Simulation",
                "Simulate FCFS, SJF, and Round Robin scheduling and compare turnaround & waiting times.",
                Instant.now().plusSeconds(9 * 86400L), new BigDecimal("20.00"));
        if (osAssign != null) {
            enriched += ensureSubmission(osAssign, s3, "Submitted Python simulation comparing Gantt charts for quantum = 2, 4, and 6 ms.",
                    "SUBMITTED", null, null, null);
        }

        Assignment eceAssign = ensureAssignment(existingAssigns, inst, signals, eceSecA, f2,
                "Fourier Transform Signal Filtering Lab",
                "Apply FFT low-pass and band-pass filters on sample audio waveforms and summarize SNR improvement.",
                Instant.now().plusSeconds(6 * 86400L), new BigDecimal("20.00"));
        if (eceAssign != null) {
            enriched += ensureSubmission(eceAssign, s4, "Completed MATLAB/Python FFT filtering notebook with before/after spectrum plots.",
                    "GRADED", new BigDecimal("19.00"), "Very clear spectral plots and accurate filter cutoff tuning.", teacherUser2);
        }

        // 7. Extra Study Materials (idempotent by title)
        List<StudyMaterial> existingMats = matRepo.findByInstitutionIdOrderByCreatedAtDesc(inst.getId());
        enriched += ensureMaterial(existingMats, inst, dsa, teacherUser1,
                "Graph Algorithms & Shortest Path Notes",
                "Lecture notes covering BFS, DFS, Dijkstra, Bellman-Ford, and minimum spanning trees.",
                "PDF", "dsa-graph-algorithms.pdf", 312400L);
        enriched += ensureMaterial(existingMats, inst, os, teacherUser1,
                "Process Synchronization & Deadlocks Slides",
                "Slide deck on mutexes, semaphores, classic concurrency problems, and Banker's algorithm.",
                "SLIDES", "os-synchronization-slides.pdf", 528900L);
        enriched += ensureMaterial(existingMats, inst, dsaLab, teacherUser1,
                "Algorithms Lab Manual — Fall 2026",
                "Weekly lab problem statements, input formats, and evaluation rubric for CS304L.",
                "DOCUMENT", "cs304l-lab-manual.pdf", 198400L);
        enriched += ensureMaterial(existingMats, inst, signals, teacherUser2,
                "Laplace & Z-Transform Practice Workbook",
                "Worked examples and practice sets for continuous and discrete-time transforms.",
                "PDF", "ece-transforms-workbook.pdf", 418200L);

        // 8. ECE Student fee ledger & exam result (if missing)
        if (s4 != null && studentFeeRepo.findByStudentIdOrderByDueDateAsc(s4.getId()).isEmpty()) {
            AcademicYear ay = yearRepo.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(s4.getAcademicYear());
            FeeStructure fsEce = feeStructRepo.findByInstitutionIdOrderByCreatedAtDesc(inst.getId()).stream()
                    .filter(fs -> fs.getName().contains("ECE"))
                    .findFirst()
                    .orElseGet(() -> {
                        FeeStructure fs = new FeeStructure();
                        fs.setInstitution(inst);
                        fs.setCourse(s4.getCourse());
                        fs.setSemester(s4.getSemester());
                        fs.setAcademicYear(ay);
                        fs.setName("B.Tech ECE — Semester 3 Tuition & Lab Fee");
                        fs.setTuitionFee(new BigDecimal("54000.00"));
                        fs.setExamFee(new BigDecimal("3500.00"));
                        fs.setLabFee(new BigDecimal("6000.00"));
                        fs.setOtherFee(new BigDecimal("2500.00"));
                        fs.setTotalFee(new BigDecimal("66000.00"));
                        fs.setDueDate(LocalDate.now().plusDays(25));
                        return feeStructRepo.save(fs);
                    });
            createStudentFeeAndPayment(inst, s4, fsEce, null, new BigDecimal("40000.00"), "UPI", "UTR202600044512", admin != null ? admin : principal);
            enriched++;
        }

        if (s4 != null && signals != null && resultRepo.findByStudentIdOrderByCreatedAtDesc(s4.getId()).isEmpty()) {
            String eceExamName = "ECE Mid-Semester Examination — Fall 2026";
            boolean eceExamExists = examRepo.findByInstitutionIdOrderByStartDateDesc(inst.getId()).stream()
                    .anyMatch(e -> eceExamName.equals(e.getName()));
            if (!eceExamExists) {
                AcademicYear ay = yearRepo.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(s4.getAcademicYear());
                Examination eceExam = new Examination();
                eceExam.setInstitution(inst);
                eceExam.setAcademicYear(ay);
                eceExam.setCourse(s4.getCourse());
                eceExam.setSemester(s4.getSemester());
                eceExam.setName(eceExamName);
                eceExam.setExamType("SEMESTER");
                eceExam.setStartDate(LocalDate.now().minusDays(19));
                eceExam.setEndDate(LocalDate.now().minusDays(14));
                eceExam.setStatus("PUBLISHED");
                eceExam.setPublishedAt(Instant.now());
                eceExam = examRepo.save(eceExam);

                ExamSubject esSignals = createExamSub(eceExam, signals, LocalDate.now().minusDays(19), "B-201");
                seedStudentMarksAndResult(inst, eceExam, s4, s4.getSemester(), List.of(esSignals),
                        List.of(new int[]{36, 51, 9}), teacherUser2 != null ? teacherUser2 : admin);
                enriched++;
            }
        }

        // 9. Targeted Notifications for every key person (idempotent by title)
        enriched += ensureNotification(admin, "Fee Collection Summary Updated",
                "Verified payments recorded across B.Tech CS and ECE Semester 3 ledgers. Review pending balances in Fees.",
                "FEE", "/app/fees");
        enriched += ensureNotification(admin, "Semester 3 Faculty Attendance Logged",
                "Recent attendance logs are available for CSE and ECE faculty members.",
                "ATTENDANCE", "/app/faculty");
        enriched += ensureNotification(hodUser, "Low Attendance Alert — CSE",
                "Kabir Singh (SAIT-STU-2026-0003) is below the 75% attendance threshold in CS301/CS302/CS303.",
                "ATTENDANCE", "/app/attendance");
        enriched += ensureNotification(hodUser, "DBMS Assignment Submissions Ready",
                "New student submissions for 'ER Diagram & Normalized Schema Design' are awaiting review.",
                "ASSIGNMENT", "/app/coursework");
        enriched += ensureNotification(teacherUser1, "Submissions Awaiting Evaluation",
                "Kabir Singh submitted 'Balanced Binary Trees' and 'CPU Scheduling Algorithm Simulation'.",
                "ASSIGNMENT", "/app/coursework");
        enriched += ensureNotification(teacherUser1, "Algorithms Lab Reminder",
                "CS304L practical session is scheduled for Wednesday 14:00–16:00 in CS-LAB-1.",
                "GENERAL", "/app/timetable");
        enriched += ensureNotification(teacherUser2, "ECE Mid-Semester Results Published",
                "EC301 Signals & Systems mid-semester marks have been published for B.Tech ECE Section A.",
                "RESULT", "/app/exams");
        enriched += ensureNotification(teacherUser2, "New Lab Submission Graded",
                "Isha Reddy's Fourier Transform Signal Filtering Lab evaluation is recorded.",
                "ASSIGNMENT", "/app/coursework");
        enriched += ensureNotification(studentUser1, "Fee Balance Reminder",
                "₹22,500 remains pending on your B.Tech CS Semester 3 fee ledger. Please review before the due date.",
                "FEE", "/app/fees");
        enriched += ensureNotification(studentUser1, "DBMS Assignment Feedback Posted",
                "Dr. Meera Deshmukh graded your ER Diagram & Normalized Schema Design submission (23 / 25).",
                "ASSIGNMENT", "/app/coursework");
        enriched += ensureNotification(studentUser2, "Mid-Semester Result Published",
                "Your Semester 3 marksheet is live with top performance across CS301, CS302, and CS303.",
                "RESULT", "/app/exams");
        enriched += ensureNotification(studentUser2, "Academic Merit Scholarship Applied",
                "MERIT-20 (20% tuition concession) is active on your Semester 3 fee ledger.",
                "FEE", "/app/fees");
        enriched += ensureNotification(studentUser3, "Low Attendance Warning",
                "Your current Semester 3 attendance is below 75%. Please attend upcoming CS301–CS303 sessions regularly.",
                "ATTENDANCE", "/app/attendance");
        enriched += ensureNotification(studentUser3, "Pending Semester Fee Notice",
                "Full Semester 3 fee balance (₹67,500) is pending payment. Check the Fees module for details.",
                "FEE", "/app/fees");
        enriched += ensureNotification(studentUser4, "ECE Mid-Semester Result Published",
                "Your EC301 Signals & Systems mid-semester result (96%) is now available.",
                "RESULT", "/app/exams");
        enriched += ensureNotification(studentUser4, "Fourier Transform Lab Graded",
                "Ananya Verma graded your Fourier Transform Signal Filtering Lab submission (19 / 20).",
                "ASSIGNMENT", "/app/coursework");

        // 10. Direct Messages between Admin, HOD, Teachers, and Students (only when empty)
        if (messageRepo.count() == 0) {
            seedMessage(inst, admin, hodUser, "Semester 3 Academic Review",
                    "Hi Dr. Deshmukh, please share the CSE attendance summary and any pending lab requirements ahead of the final exams.", true);
            seedMessage(inst, hodUser, admin, "Re: Semester 3 Academic Review",
                    "All CSE Section A mid-sem results are published. We are following up with Kabir Singh on his attendance shortage.", false);
            seedMessage(inst, hodUser, teacherUser1, "CS304L Lab Evaluation Schedule",
                    "Please finalize the CS304L lab rubric and grade the remaining AVL and CPU scheduling submissions this week.", false);
            seedMessage(inst, teacherUser1, studentUser1, "AVL Rotation Benchmark Feedback",
                    "Great benchmark report, Rohan. Consider presenting your asymptotic comparison during Friday's tutorial session.", false);
            seedMessage(inst, teacherUser1, studentUser3, "Attendance Follow-up — CS301 & CS303",
                    "Hi Kabir, your attendance has dropped below 75%. Let's meet after Tuesday's OS lecture to plan make-up sessions.", false);
            seedMessage(inst, studentUser2, hodUser, "Question on BCNF Decomposition",
                    "Ma'am, for my library ER schema submission, should loan history use a composite primary key with return date?", false);
            seedMessage(inst, teacherUser2, studentUser4, "ECE Signals Lab Appreciation",
                    "Well done on the FFT filtering notebook, Isha. Feel free to reference the Laplace workbook for finals prep.", false);
            seedMessage(inst, admin, teacherUser2, "ECE Fee & Exam Verification",
                    "Please confirm that all EC301 internal marks are locked before we open final hall ticket generation.", false);
            enriched += 8;
        }

        enriched += seedAdditionalPeople(inst, admin, principal);

        if (enriched > 0) {
            log.info("Enriched seeded accounts with person-specific data ({} updates/additions).", enriched);
        }
    }

    /**
     * Idempotently adds additional HODs (ECE, ME, MBA), Teachers (CSE, ECE, ME, MBA),
     * and Students across all 4 departments with full personal details, subject allocations,
     * attendance, exam marks/results, fee ledgers, and notifications.
     */
    private int seedAdditionalPeople(Institution inst, User admin, User principal) {
        int added = 0;
        User actor = admin != null ? admin : principal;
        AcademicYear ay = yearRepo.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(null);
        if (ay == null) return 0;

        // 1. Ensure all 4 departments exist
        Department cse = deptRepo.findByInstitutionIdAndCode(inst.getId(), "CSE").orElse(null);
        Department ece = deptRepo.findByInstitutionIdAndCode(inst.getId(), "ECE").orElse(null);
        Department me = deptRepo.findByInstitutionIdAndCode(inst.getId(), "ME").orElse(null);
        Department mba = deptRepo.findByInstitutionIdAndCode(inst.getId(), "MBA").orElse(null);
        if (cse == null || ece == null) return 0;

        // 2. Ensure courses, semesters, subjects & sections for all 4 departments
        List<Course> courses = courseRepo.findByInstitutionIdAndDeletedFalseOrderByNameAsc(inst.getId());
        Course btechCs = courses.stream().filter(c -> "BTECH-CS".equalsIgnoreCase(c.getCode())).findFirst().orElse(null);
        Course btechEce = courses.stream().filter(c -> "BTECH-ECE".equalsIgnoreCase(c.getCode())).findFirst().orElse(null);
        Course btechMe = me == null ? null : courses.stream()
                .filter(c -> "BTECH-ME".equalsIgnoreCase(c.getCode())).findFirst()
                .orElseGet(() -> createCourse(inst, me, "BTECH-ME", "B.Tech Mechanical Engineering", "UNDERGRADUATE", 4, 8));
        Course mbaGen = mba == null ? null : courses.stream()
                .filter(c -> "MBA-GEN".equalsIgnoreCase(c.getCode())).findFirst()
                .orElseGet(() -> createCourse(inst, mba, "MBA-GEN", "Master of Business Administration", "POSTGRADUATE", 2, 4));
        if (btechCs == null || btechEce == null) return 0;

        Semester csSem3 = ensureSemesters(btechCs, ay, 8).get(2);
        Semester eceSem3 = ensureSemesters(btechEce, ay, 8).get(2);
        Semester meSem3 = btechMe != null ? ensureSemesters(btechMe, ay, 8).get(2) : null;
        Semester mbaSem1 = mbaGen != null ? ensureSemesters(mbaGen, ay, 4).get(0) : null;

        Subject cn = ensureSubject(inst, cse, btechCs, csSem3, "CS305", "Computer Networks", "3.0", "THEORY");
        Subject de = ensureSubject(inst, ece, btechEce, eceSem3, "EC302", "Digital Electronics", "3.0", "THEORY");
        Subject thermo = (me != null && meSem3 != null)
                ? ensureSubject(inst, me, btechMe, meSem3, "ME301", "Engineering Thermodynamics", "4.0", "THEORY") : null;
        Subject finMgmt = (mba != null && mbaSem1 != null)
                ? ensureSubject(inst, mba, mbaGen, mbaSem1, "MB101", "Financial Management", "4.0", "THEORY") : null;

        // 3. Add 3 more HODs (ECE, ME, MBA) — bringing HOD total from 1 -> 4
        User hodEceUser = ensureUser(inst, "hod.ece", "hod.ece@sait.edu", "Hod@12345", "Dr. Arvind", "Krishnan", "HOD", "+91 98450 10011");
        User hodMeUser = ensureUser(inst, "hod.me", "hod.me@sait.edu", "Hod@12345", "Dr. Sanjay", "Kulkarni", "HOD", "+91 98450 10012");
        User hodMbaUser = ensureUser(inst, "hod.mba", "hod.mba@sait.edu", "Hod@12345", "Dr. Kavita", "Iyer", "HOD", "+91 98450 10013");

        if (ece.getHodUser() == null && hodEceUser != null) { ece.setHodUser(hodEceUser); deptRepo.save(ece); added++; }
        if (me != null && me.getHodUser() == null && hodMeUser != null) { me.setHodUser(hodMeUser); deptRepo.save(me); added++; }
        if (mba != null && mba.getHodUser() == null && hodMbaUser != null) { mba.setHodUser(hodMbaUser); deptRepo.save(mba); added++; }

        Faculty fHodEce = ensureFaculty(inst, hodEceUser, ece, "SAIT-FAC-0004", "Professor & HOD",
                "Ph.D. Signal Processing", "Wireless Communications", 14,
                LocalDate.of(1981, 6, 18), "MALE", "A+", "14 Malleshwaram 8th Cross", "Bengaluru", "Karnataka", "+91 98450 77004");
        Faculty fHodMe = me == null ? null : ensureFaculty(inst, hodMeUser, me, "SAIT-FAC-0005", "Professor & HOD",
                "Ph.D. Thermal Engineering", "Fluid Dynamics & Robotics", 18,
                LocalDate.of(1976, 12, 3), "MALE", "O+", "51 Basavanagudi Gandhi Bazaar", "Bengaluru", "Karnataka", "+91 98450 77005");
        Faculty fHodMba = mba == null ? null : ensureFaculty(inst, hodMbaUser, mba, "SAIT-FAC-0006", "Professor & HOD",
                "Ph.D. Finance & Strategy", "Corporate Finance", 15,
                LocalDate.of(1980, 8, 25), "FEMALE", "AB+", "9 Whitefield Palm Meadows", "Bengaluru", "Karnataka", "+91 98450 77006");

        // 4. Add 4 more Teachers (CSE, ECE, ME, MBA) — bringing Teachers from 2 -> 6 (Faculty total 3 -> 10)
        User tCse2User = ensureUser(inst, "neha.joshi", "neha.joshi@sait.edu", "Teacher@123", "Neha", "Joshi", "TEACHER", "+91 98450 10021");
        User tEce2User = ensureUser(inst, "siddharth.menon", "siddharth.menon@sait.edu", "Teacher@123", "Siddharth", "Menon", "TEACHER", "+91 98450 10022");
        User tMe1User = ensureUser(inst, "pooja.deshpande", "pooja.deshpande@sait.edu", "Teacher@123", "Pooja", "Deshpande", "TEACHER", "+91 98450 10023");
        User tMba1User = ensureUser(inst, "raghav.bhat", "raghav.bhat@sait.edu", "Teacher@123", "Raghavendra", "Bhat", "TEACHER", "+91 98450 10024");

        Faculty fTCse2 = ensureFaculty(inst, tCse2User, cse, "SAIT-FAC-0007", "Assistant Professor",
                "M.Tech Cloud Computing", "Computer Networks & Security", 7,
                LocalDate.of(1990, 5, 11), "FEMALE", "B+", "33 JP Nagar 2nd Phase", "Bengaluru", "Karnataka", "+91 98450 77007");
        Faculty fTEce2 = ensureFaculty(inst, tEce2User, ece, "SAIT-FAC-0008", "Associate Professor",
                "Ph.D. Embedded Systems", "FPGA & IoT Hardware", 11,
                LocalDate.of(1985, 10, 19), "MALE", "O+", "64 Marathahalli Ring Road", "Bengaluru", "Karnataka", "+91 98450 77008");
        Faculty fTMe1 = me == null ? null : ensureFaculty(inst, tMe1User, me, "SAIT-FAC-0009", "Assistant Professor",
                "M.Tech CAD/CAM", "Manufacturing Automation", 8,
                LocalDate.of(1989, 1, 28), "FEMALE", "A-", "18 Rajajinagar 3rd Block", "Bengaluru", "Karnataka", "+91 98450 77009");
        Faculty fTMba1 = mba == null ? null : ensureFaculty(inst, tMba1User, mba, "SAIT-FAC-0010", "Associate Professor",
                "Ph.D. Marketing Analytics", "Business Strategy & Data", 9,
                LocalDate.of(1987, 3, 9), "MALE", "B-", "27 Electronic City Phase 1", "Bengaluru", "Karnataka", "+91 98450 77010");

        Section csSecA = ensureSection(inst, btechCs, csSem3, "A", 60, tCse2User);
        Section eceSecA = ensureSection(inst, btechEce, eceSem3, "A", 60, tEce2User);
        Section meSecA = (btechMe != null && meSem3 != null) ? ensureSection(inst, btechMe, meSem3, "A", 60, tMe1User) : null;
        Section mbaSecA = (mbaGen != null && mbaSem1 != null) ? ensureSection(inst, mbaGen, mbaSem1, "A", 60, tMba1User) : null;

        ensureFacSub(fTCse2, cn, csSecA, ay);
        ensureFacSub(fHodEce, de, eceSecA, ay);
        ensureFacSub(fTEce2, de, eceSecA, ay);
        ensureFacSub(fTMe1, thermo, meSecA, ay);
        ensureFacSub(fHodMe, thermo, meSecA, ay);
        ensureFacSub(fTMba1, finMgmt, mbaSecA, ay);
        ensureFacSub(fHodMba, finMgmt, mbaSecA, ay);

        // 5-day attendance for all new faculty
        added += seedFacultyAttendance(inst, fHodEce, actor, -1, null, null);
        added += seedFacultyAttendance(inst, fHodMe, actor, 1, "LEAVE", "Faculty senate meeting");
        added += seedFacultyAttendance(inst, fHodMba, actor, -1, null, null);
        added += seedFacultyAttendance(inst, fTCse2, actor, -1, null, null);
        added += seedFacultyAttendance(inst, fTEce2, actor, 3, "LEAVE", "Industry lab visit");
        added += seedFacultyAttendance(inst, fTMe1, actor, -1, null, null);
        added += seedFacultyAttendance(inst, fTMba1, actor, -1, null, null);

        // 5. Add 8 more Students across CSE, ECE, ME, and MBA — bringing Students from 4 -> 12
        Scholarship merit = scholarshipRepo.findByInstitutionIdOrderByNameAsc(inst.getId()).stream()
                .filter(s -> "MERIT-20".equalsIgnoreCase(s.getCode())).findFirst().orElse(null);

        List<FeeStructure> allFees = feeStructRepo.findByInstitutionIdOrderByCreatedAtDesc(inst.getId());
        FeeStructure fsCs = allFees.stream().filter(f -> f.getCourse().getId().equals(btechCs.getId())).findFirst().orElse(null);
        FeeStructure fsEce = allFees.stream().filter(f -> f.getCourse().getId().equals(btechEce.getId())).findFirst().orElse(null);
        FeeStructure fsMe = (btechMe != null && meSem3 != null)
                ? allFees.stream().filter(f -> f.getCourse().getId().equals(btechMe.getId())).findFirst()
                    .orElseGet(() -> createFeeStructure(inst, btechMe, meSem3, ay, "B.Tech ME — Semester 3 Tuition & Lab Fee",
                            "52000.00", "3500.00", "6000.00", "2500.00", "64000.00", 28))
                : null;
        FeeStructure fsMba = (mbaGen != null && mbaSem1 != null)
                ? allFees.stream().filter(f -> f.getCourse().getId().equals(mbaGen.getId())).findFirst()
                    .orElseGet(() -> createFeeStructure(inst, mbaGen, mbaSem1, ay, "MBA — Semester 1 Tuition Fee",
                            "72000.00", "4000.00", "2000.00", "3000.00", "81000.00", 21))
                : null;

        // CSE Students (3 new)
        Student s5 = ensureStudent(inst, "aarav.gupta", "aarav.gupta@sait.edu", "Aarav", "Gupta", "+91 98450 20005",
                cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0005", "ADM202600005", "CS26004",
                LocalDate.of(2006, 2, 11), "MALE", "O+", "Indian", "General",
                "Rajesh Gupta", "+91 98450 55005", "rajesh.gupta@example.com", "FATHER",
                "12 Malviya Nagar", "Jaipur", "Rajasthan", "302017", "CBSE Class XII — 89.2%");
        Student s6 = ensureStudent(inst, "megha.nair", "megha.nair@sait.edu", "Megha", "Nair", "+91 98450 20006",
                cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0006", "ADM202600006", "CS26005",
                LocalDate.of(2006, 9, 5), "FEMALE", "A+", "Indian", "General",
                "Sunil Nair", "+91 98450 55006", "sunil.nair@example.com", "FATHER",
                "45 Marine Drive Apartments", "Kochi", "Kerala", "682031", "ISC Class XII — 96.1%");
        Student s7 = ensureStudent(inst, "aditya.kulkarni", "aditya.kulkarni@sait.edu", "Aditya", "Kulkarni", "+91 98450 20007",
                cse, btechCs, csSem3, csSecA, ay, "SAIT-STU-2026-0007", "ADM202600007", "CS26006",
                LocalDate.of(2005, 12, 22), "MALE", "B+", "Indian", "General",
                "Prakash Kulkarni", "+91 98450 55007", "prakash.kulkarni@example.com", "FATHER",
                "78 Kothrud Hillview", "Pune", "Maharashtra", "411038", "MSBSHSE Class XII — 87.5%");

        // ECE Students (3 new)
        Student s8 = ensureStudent(inst, "sneha.rao", "sneha.rao@sait.edu", "Sneha", "Rao", "+91 98450 20008",
                ece, btechEce, eceSem3, eceSecA, ay, "SAIT-STU-2026-0008", "ADM202600008", "EC26002",
                LocalDate.of(2006, 4, 17), "FEMALE", "AB-", "Indian", "General",
                "Mohan Rao", "+91 98450 55008", "mohan.rao@example.com", "FATHER",
                "29 Saraswathipuram", "Mysuru", "Karnataka", "570009", "Karnataka PUC — 94.8%");
        Student s9 = ensureStudent(inst, "varun.hegde", "varun.hegde@sait.edu", "Varun", "Hegde", "+91 98450 20009",
                ece, btechEce, eceSem3, eceSecA, ay, "SAIT-STU-2026-0009", "ADM202600009", "EC26003",
                LocalDate.of(2005, 10, 30), "MALE", "O-", "Indian", "OBC",
                "Deepak Hegde", "+91 98450 55009", "deepak.hegde@example.com", "FATHER",
                "16 Kadri Kambla Road", "Mangaluru", "Karnataka", "575004", "Karnataka PUC — 81.4%");
        Student s10 = ensureStudent(inst, "tanvi.joshi", "tanvi.joshi@sait.edu", "Tanvi", "Joshi", "+91 98450 20010",
                ece, btechEce, eceSem3, eceSecA, ay, "SAIT-STU-2026-0010", "ADM202600010", "EC26004",
                LocalDate.of(2006, 6, 8), "FEMALE", "A+", "Indian", "General",
                "Anil Joshi", "+91 98450 55010", "anil.joshi@example.com", "FATHER",
                "91 Dharampeth Extension", "Nagpur", "Maharashtra", "440010", "CBSE Class XII — 90.7%");

        // ME & MBA Students (2 new)
        Student s11 = (me == null || btechMe == null || meSem3 == null) ? null :
                ensureStudent(inst, "karthik.gowda", "karthik.gowda@sait.edu", "Karthik", "Gowda", "+91 98450 20011",
                        me, btechMe, meSem3, meSecA, ay, "SAIT-STU-2026-0011", "ADM202600011", "ME26001",
                        LocalDate.of(2006, 1, 15), "MALE", "B+", "Indian", "OBC",
                        "Ramesh Gowda", "+91 98450 55011", "ramesh.gowda@example.com", "FATHER",
                        "5 Vidyanagar Main Road", "Hubballi", "Karnataka", "580031", "Karnataka PUC — 88.3%");
        Student s12 = (mba == null || mbaGen == null || mbaSem1 == null) ? null :
                ensureStudent(inst, "nandini.kapoor", "nandini.kapoor@sait.edu", "Nandini", "Kapoor", "+91 98450 20012",
                        mba, mbaGen, mbaSem1, mbaSecA, ay, "SAIT-STU-2026-0012", "ADM202600012", "MB26001",
                        LocalDate.of(2002, 8, 19), "FEMALE", "A+", "Indian", "General",
                        "Vikash Kapoor", "+91 98450 55012", "vikash.kapoor@example.com", "FATHER",
                        "104 Bandra West Linking Road", "Mumbai", "Maharashtra", "400050", "B.Com Honours — 86.7%");

        // 6. Seed student attendance (idempotent per student/subject/date/slot)
        LocalDate attStart = LocalDate.now().minusDays(10);
        Faculty f1 = facultyRepo.findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(inst.getId()).stream()
                .filter(f -> "SAIT-FAC-0002".equals(f.getFacultyCode())).findFirst().orElse(fTCse2);
        Faculty f2 = facultyRepo.findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(inst.getId()).stream()
                .filter(f -> "SAIT-FAC-0003".equals(f.getFacultyCode())).findFirst().orElse(fTEce2);
        Subject signals = subRepo.findByInstitutionIdAndDeletedFalseOrderByCodeAsc(inst.getId()).stream()
                .filter(s -> "EC301".equals(s.getCode())).findFirst().orElse(de);

        added += seedStudentAttendance(inst, s5, cn, csSecA, fTCse2, attStart, 8, new int[]{5}, tCse2User);
        added += seedStudentAttendance(inst, s6, cn, csSecA, fTCse2, attStart, 8, new int[]{}, tCse2User);
        added += seedStudentAttendance(inst, s7, cn, csSecA, fTCse2, attStart, 8, new int[]{2}, tCse2User);
        added += seedStudentAttendance(inst, s8, de, eceSecA, fTEce2, attStart, 8, new int[]{}, tEce2User);
        added += seedStudentAttendance(inst, s9, signals, eceSecA, f2, attStart, 8, new int[]{0, 3, 6}, f2 != null ? f2.getUser() : actor);
        added += seedStudentAttendance(inst, s10, de, eceSecA, fTEce2, attStart, 8, new int[]{4}, tEce2User);
        added += seedStudentAttendance(inst, s11, thermo, meSecA, fTMe1, attStart, 8, new int[]{1}, tMe1User);
        added += seedStudentAttendance(inst, s12, finMgmt, mbaSecA, fTMba1, attStart, 8, new int[]{}, tMba1User);

        // 7. Seed exam marks & published results for new CSE & ECE students on existing exams
        List<Examination> exams = examRepo.findByInstitutionIdOrderByStartDateDesc(inst.getId());
        Examination csExam = exams.stream().filter(e -> "Mid-Semester Examination — Fall 2026".equals(e.getName())).findFirst().orElse(null);
        Examination eceExam = exams.stream().filter(e -> "ECE Mid-Semester Examination — Fall 2026".equals(e.getName())).findFirst().orElse(null);

        if (csExam != null) {
            List<ExamSubject> csEs = examSubRepo.findByExaminationIdOrderByExamDateAsc(csExam.getId());
            if (csEs.size() >= 3) {
                added += ensureStudentResult(inst, csExam, s5, csSem3, csEs.subList(0, 3),
                        List.of(new int[]{31, 45, 8}, new int[]{33, 47, 9}, new int[]{29, 43, 8}), f1 != null ? f1.getUser() : actor);
                added += ensureStudentResult(inst, csExam, s6, csSem3, csEs.subList(0, 3),
                        List.of(new int[]{39, 55, 10}, new int[]{38, 53, 9}, new int[]{36, 51, 9}), f1 != null ? f1.getUser() : actor);
                added += ensureStudentResult(inst, csExam, s7, csSem3, csEs.subList(0, 3),
                        List.of(new int[]{27, 40, 7}, new int[]{30, 42, 8}, new int[]{28, 39, 7}), f1 != null ? f1.getUser() : actor);
            }
        }
        if (eceExam != null) {
            List<ExamSubject> eceEs = examSubRepo.findByExaminationIdOrderByExamDateAsc(eceExam.getId());
            if (!eceEs.isEmpty()) {
                List<ExamSubject> first = List.of(eceEs.get(0));
                added += ensureStudentResult(inst, eceExam, s8, eceSem3, first, List.of(new int[]{37, 52, 9}), f2 != null ? f2.getUser() : actor);
                added += ensureStudentResult(inst, eceExam, s9, eceSem3, first, List.of(new int[]{23, 33, 6}), f2 != null ? f2.getUser() : actor);
                added += ensureStudentResult(inst, eceExam, s10, eceSem3, first, List.of(new int[]{33, 46, 9}), f2 != null ? f2.getUser() : actor);
            }
        }

        // 8. Seed fee ledgers & verified payments (only if student has no fee ledger yet)
        added += ensureFeeLedger(inst, s5, fsCs, null, new BigDecimal("67500.00"), "UPI", "UTR202600050005", actor);
        added += ensureFeeLedger(inst, s6, fsCs, merit, new BigDecimal("54000.00"), "BANK_TRANSFER", "NEFT202600060006", actor);
        added += ensureFeeLedger(inst, s7, fsCs, null, new BigDecimal("35000.00"), "CARD", "CARD202600070007", actor);
        added += ensureFeeLedger(inst, s8, fsEce, merit, new BigDecimal("52800.00"), "BANK_TRANSFER", "NEFT202600080008", actor);
        added += ensureFeeLedger(inst, s9, fsEce, null, BigDecimal.ZERO, null, null, actor);
        added += ensureFeeLedger(inst, s10, fsEce, null, new BigDecimal("66000.00"), "UPI", "UTR202600100010", actor);
        added += ensureFeeLedger(inst, s11, fsMe, null, new BigDecimal("40000.00"), "UPI", "UTR202600110011", actor);
        added += ensureFeeLedger(inst, s12, fsMba, null, new BigDecimal("81000.00"), "BANK_TRANSFER", "NEFT202600120012", actor);

        // 9. Targeted notifications for new HODs, Teachers, and Students
        added += ensureNotification(hodEceUser, "ECE Department Assigned", "You are assigned as Head of Department for Electronics & Communication (4 students, 3 faculty).", "GENERAL", "/app/departments");
        added += ensureNotification(hodMeUser, "Mechanical Department Active", "B.Tech ME Semester 3 section and faculty records are ready for review.", "GENERAL", "/app/departments");
        added += ensureNotification(hodMbaUser, "MBA Semester 1 Ready", "MBA-GEN curriculum, MB101 Financial Management, and student ledger are active.", "GENERAL", "/app/departments");
        added += ensureNotification(tCse2User, "Subject Assigned: CS305", "You are assigned to teach CS305 Computer Networks for B.Tech CS Section A.", "GENERAL", "/app/faculty");
        added += ensureNotification(tEce2User, "Subject Assigned: EC302", "You are assigned to teach EC302 Digital Electronics for B.Tech ECE Section A.", "GENERAL", "/app/faculty");
        added += ensureNotification(tMe1User, "Subject Assigned: ME301", "You are assigned to teach ME301 Engineering Thermodynamics for B.Tech ME Section A.", "GENERAL", "/app/faculty");
        added += ensureNotification(tMba1User, "Subject Assigned: MB101", "You are assigned to teach MB101 Financial Management for MBA Section A.", "GENERAL", "/app/faculty");
        if (s6 != null) added += ensureNotification(s6.getUser(), "Academic Merit Scholarship Applied", "MERIT-20 (20% tuition concession) is active on your Semester 3 fee ledger.", "FEE", "/app/fees");
        if (s8 != null) added += ensureNotification(s8.getUser(), "Academic Merit Scholarship Applied", "MERIT-20 (20% tuition concession) is active on your B.Tech ECE fee ledger.", "FEE", "/app/fees");
        if (s9 != null) added += ensureNotification(s9.getUser(), "Low Attendance Warning", "Your attendance in EC301 Signals & Systems is below 75%. Please attend upcoming lectures.", "ATTENDANCE", "/app/attendance");
        if (s11 != null) added += ensureNotification(s11.getUser(), "Welcome to B.Tech ME Semester 3", "Your student profile, timetable, and fee ledger are now active in EduTrack.", "GENERAL", "/app");
        if (s12 != null) added += ensureNotification(s12.getUser(), "Welcome to MBA Semester 1", "Your MBA enrollment and paid tuition receipt are available in EduTrack.", "FEE", "/app/fees");

        return added;
    }

    private User ensureUser(Institution inst, String username, String email, String rawPass,
                            String fn, String ln, String roleName, String phone) {
        return userRepo.findByEmailIgnoreCaseAndDeletedFalse(email).orElseGet(() -> {
            User u = createUser(inst, username, email, rawPass, fn, ln, roleName);
            u.setPhone(phone);
            return userRepo.save(u);
        });
    }

    private List<Semester> ensureSemesters(Course c, AcademicYear ay, int count) {
        List<Semester> existing = semRepo.findByCourseIdOrderBySemesterNumberAsc(c.getId());
        if (existing.size() >= count) return existing;
        Map<Integer, Semester> byNum = new HashMap<>();
        existing.forEach(s -> byNum.put(s.getSemesterNumber(), s));
        List<Semester> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Semester s = byNum.get(i);
            if (s == null) {
                s = new Semester();
                s.setCourse(c);
                s.setSemesterNumber(i);
                s.setName("Semester " + i);
                s.setAcademicYear(ay);
                s = semRepo.save(s);
            }
            result.add(s);
        }
        return result;
    }

    private Subject ensureSubject(Institution inst, Department d, Course c, Semester s,
                                  String code, String name, String cr, String type) {
        return subRepo.findByInstitutionIdAndDeletedFalseOrderByCodeAsc(inst.getId()).stream()
                .filter(sub -> code.equalsIgnoreCase(sub.getCode()))
                .findFirst()
                .orElseGet(() -> createSubject(inst, d, c, s, code, name, cr, type));
    }

    private Section ensureSection(Institution inst, Course c, Semester s, String name, int cap, User advisor) {
        return secRepo.findByCourseIdAndSemesterIdOrderByNameAsc(c.getId(), s.getId()).stream()
                .filter(sec -> name.equalsIgnoreCase(sec.getName()))
                .findFirst()
                .orElseGet(() -> createSection(inst, c, s, name, cap, advisor));
    }

    private Faculty ensureFaculty(Institution inst, User u, Department d, String code, String desig,
                                  String qual, String spec, int exp, LocalDate dob, String gender,
                                  String bloodGroup, String address, String city, String state, String emerg) {
        if (u == null || d == null) return null;
        return facultyRepo.findByUserIdAndDeletedFalse(u.getId()).orElseGet(() -> {
            Set<String> usedCodes = new HashSet<>();
            facultyRepo.findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(inst.getId())
                    .forEach(ef -> usedCodes.add(ef.getFacultyCode()));
            String finalCode = code;
            int seq = 100;
            while (usedCodes.contains(finalCode)) {
                finalCode = inst.getCode() + "-FAC-" + String.format("%04d", seq++);
            }
            Faculty f = createFaculty(inst, u, d, finalCode, desig, qual, spec, exp);
            f.setDateOfBirth(dob);
            f.setGender(gender);
            f.setBloodGroup(bloodGroup);
            f.setAddress(address);
            f.setCity(city);
            f.setState(state);
            f.setEmergencyContact(emerg);
            return facultyRepo.save(f);
        });
    }

    private void ensureFacSub(Faculty f, Subject s, Section sec, AcademicYear ay) {
        if (f == null || s == null || sec == null) return;
        if (!facSubRepo.existsByFacultyIdAndSubjectIdAndSectionId(f.getId(), s.getId(), sec.getId())) {
            assignFacSub(f, s, sec, ay);
        }
    }

    private Student ensureStudent(Institution inst, String username, String email, String fn, String ln, String phone,
                                  Department d, Course c, Semester sem, Section sec, AcademicYear ay,
                                  String code, String adm, String roll, LocalDate dob, String gender, String blood,
                                  String nationality, String category, String gName, String gPhone, String gEmail,
                                  String gRel, String address, String city, String state, String postal, String prevEdu) {
        Optional<User> existingUser = userRepo.findByEmailIgnoreCaseAndDeletedFalse(email);
        if (existingUser.isPresent()) {
            Optional<Student> existingStudent = studentRepo.findByUserIdAndDeletedFalse(existingUser.get().getId());
            if (existingStudent.isPresent()) return existingStudent.get();
        }
        User u = existingUser.orElseGet(() -> ensureUser(inst, username, email, "Student@123", fn, ln, "STUDENT", phone));
        String finalCode = code;
        int cSeq = 100;
        while (studentRepo.findByStudentCode(finalCode).isPresent()) {
            finalCode = inst.getCode() + "-STU-2026-" + String.format("%04d", cSeq++);
        }
        String finalAdm = adm;
        int aSeq = 100;
        while (studentRepo.findByAdmissionNumber(finalAdm).isPresent()) {
            finalAdm = "ADM2026" + String.format("%05d", aSeq++);
        }
        Student s = createStudent(inst, u, d, c, sem, sec, ay, finalCode, finalAdm, gName, gPhone, city);
        s.setRollNumber(roll);
        s.setDateOfBirth(dob);
        s.setGender(gender);
        s.setBloodGroup(blood);
        s.setNationality(nationality);
        s.setCategory(category);
        s.setGuardianEmail(gEmail);
        s.setGuardianRelation(gRel);
        s.setAddress(address);
        s.setState(state);
        s.setPostalCode(postal);
        s.setPreviousEducation(prevEdu);
        return studentRepo.save(s);
    }

    private int seedStudentAttendance(Institution inst, Student s, Subject sub, Section sec, Faculty fac,
                                      LocalDate start, int days, int[] absentIndices, User actor) {
        if (s == null || sub == null || sec == null) return 0;
        Set<Integer> absents = new HashSet<>();
        for (int idx : absentIndices) absents.add(idx);
        int added = 0;
        for (int d = 0; d < days; d++) {
            LocalDate dt = start.plusDays(d);
            if (attRepo.findByStudentIdAndSubjectIdAndAttendanceDateAndSessionSlot(s.getId(), sub.getId(), dt, "SESSION_1").isEmpty()) {
                markAtt(inst, s, sub, sec, fac, dt, absents.contains(d) ? "ABSENT" : "PRESENT", actor);
                added++;
            }
        }
        return added;
    }

    private int ensureStudentResult(Institution inst, Examination exam, Student s, Semester sem,
                                    List<ExamSubject> esList, List<int[]> scores, User actor) {
        if (s == null || exam == null || esList.isEmpty()) return 0;
        if (resultRepo.findByExaminationIdAndStudentId(exam.getId(), s.getId()).isPresent()) return 0;
        seedStudentMarksAndResult(inst, exam, s, sem, esList, scores, actor);
        return 1;
    }

    private FeeStructure createFeeStructure(Institution inst, Course c, Semester sem, AcademicYear ay,
                                            String name, String tuition, String exam, String lab, String other,
                                            String total, int dueDays) {
        FeeStructure fs = new FeeStructure();
        fs.setInstitution(inst);
        fs.setCourse(c);
        fs.setSemester(sem);
        fs.setAcademicYear(ay);
        fs.setName(name);
        fs.setTuitionFee(new BigDecimal(tuition));
        fs.setExamFee(new BigDecimal(exam));
        fs.setLabFee(new BigDecimal(lab));
        fs.setOtherFee(new BigDecimal(other));
        fs.setTotalFee(new BigDecimal(total));
        fs.setDueDate(LocalDate.now().plusDays(dueDays));
        return feeStructRepo.save(fs);
    }

    private int ensureFeeLedger(Institution inst, Student s, FeeStructure fs, Scholarship sch,
                                BigDecimal paid, String method, String ref, User actor) {
        if (s == null || fs == null) return 0;
        if (!studentFeeRepo.findByStudentIdOrderByDueDateAsc(s.getId()).isEmpty()) return 0;
        createStudentFeeAndPayment(inst, s, fs, sch, paid, method, ref, actor);
        return 1;
    }

    private int setPhoneIfBlank(String email, String phone) {
        return userRepo.findByEmailIgnoreCaseAndDeletedFalse(email).map(u -> {
            if (u.getPhone() == null || u.getPhone().isBlank()) {
                u.setPhone(phone);
                userRepo.save(u);
                return 1;
            }
            return 0;
        }).orElse(0);
    }

    private Faculty enrichFaculty(User user, LocalDate dob, String gender, String bloodGroup,
                                  String address, String city, String state, String emergencyContact) {
        if (user == null) return null;
        return facultyRepo.findByUserIdAndDeletedFalse(user.getId()).map(f -> {
            boolean dirty = false;
            if (f.getDateOfBirth() == null) { f.setDateOfBirth(dob); dirty = true; }
            if (f.getGender() == null || f.getGender().isBlank()) { f.setGender(gender); dirty = true; }
            if (f.getBloodGroup() == null || f.getBloodGroup().isBlank()) { f.setBloodGroup(bloodGroup); dirty = true; }
            if (f.getAddress() == null || f.getAddress().isBlank()) { f.setAddress(address); dirty = true; }
            if (f.getCity() == null || f.getCity().isBlank()) { f.setCity(city); dirty = true; }
            if (f.getState() == null || f.getState().isBlank()) { f.setState(state); dirty = true; }
            if (f.getEmergencyContact() == null || f.getEmergencyContact().isBlank()) { f.setEmergencyContact(emergencyContact); dirty = true; }
            return dirty ? facultyRepo.save(f) : f;
        }).orElse(null);
    }

    private int seedFacultyAttendance(Institution inst, Faculty f, User marker, int leaveOffset, String leaveStatus, String remark) {
        int added = 0;
        LocalDate start = LocalDate.now().minusDays(5);
        for (int i = 0; i < 5; i++) {
            LocalDate dt = start.plusDays(i);
            if (facAttRepo.findByFacultyIdAndAttendanceDate(f.getId(), dt).isEmpty()) {
                FacultyAttendance fa = new FacultyAttendance();
                fa.setInstitution(inst);
                fa.setFaculty(f);
                fa.setAttendanceDate(dt);
                boolean isLeave = (i == leaveOffset && leaveStatus != null);
                fa.setStatus(isLeave ? leaveStatus : "PRESENT");
                fa.setRemarks(isLeave ? remark : "Regular campus duty");
                fa.setMarkedBy(marker);
                facAttRepo.save(fa);
                added++;
            }
        }
        return added;
    }

    private Student enrichStudent(User user, String rollNumber, LocalDate dob, String gender, String bloodGroup,
                                  String nationality, String category, String guardianEmail, String guardianRelation,
                                  String address, String city, String state, String postalCode, String previousEducation) {
        if (user == null) return null;
        return studentRepo.findByUserIdAndDeletedFalse(user.getId()).map(s -> {
            boolean dirty = false;
            if (s.getRollNumber() == null || s.getRollNumber().isBlank()) { s.setRollNumber(rollNumber); dirty = true; }
            if (s.getDateOfBirth() == null) { s.setDateOfBirth(dob); dirty = true; }
            if (s.getGender() == null || s.getGender().isBlank()) { s.setGender(gender); dirty = true; }
            if (s.getBloodGroup() == null || s.getBloodGroup().isBlank()) { s.setBloodGroup(bloodGroup); dirty = true; }
            if (s.getNationality() == null || s.getNationality().isBlank()) { s.setNationality(nationality); dirty = true; }
            if (s.getCategory() == null || s.getCategory().isBlank()) { s.setCategory(category); dirty = true; }
            if (s.getGuardianEmail() == null || s.getGuardianEmail().isBlank()) { s.setGuardianEmail(guardianEmail); dirty = true; }
            if (s.getGuardianRelation() == null || s.getGuardianRelation().isBlank()) { s.setGuardianRelation(guardianRelation); dirty = true; }
            if (s.getAddress() == null || s.getAddress().isBlank()) { s.setAddress(address); dirty = true; }
            if (s.getCity() == null || s.getCity().isBlank()) { s.setCity(city); dirty = true; }
            if (s.getState() == null || s.getState().isBlank()) { s.setState(state); dirty = true; }
            if (s.getPostalCode() == null || s.getPostalCode().isBlank()) { s.setPostalCode(postalCode); dirty = true; }
            if (s.getPreviousEducation() == null || s.getPreviousEducation().isBlank()) { s.setPreviousEducation(previousEducation); dirty = true; }
            return dirty ? studentRepo.save(s) : s;
        }).orElse(null);
    }

    private Assignment ensureAssignment(List<Assignment> existing, Institution inst, Subject sub, Section sec, Faculty fac,
                                        String title, String desc, Instant due, BigDecimal maxMarks) {
        if (sub == null || fac == null) return null;
        return existing.stream()
                .filter(a -> title.equalsIgnoreCase(a.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    Assignment a = new Assignment();
                    a.setInstitution(inst);
                    a.setSubject(sub);
                    a.setSection(sec);
                    a.setFaculty(fac);
                    a.setTitle(title);
                    a.setDescription(desc);
                    a.setDueDate(due);
                    a.setMaxMarks(maxMarks);
                    return assignRepo.save(a);
                });
    }

    private int ensureSubmission(Assignment a, Student s, String content, String status,
                                 BigDecimal marks, String feedback, User grader) {
        if (a == null || s == null) return 0;
        if (submisRepo.findByAssignmentIdAndStudentId(a.getId(), s.getId()).isPresent()) return 0;
        Submission sub = new Submission();
        sub.setAssignment(a);
        sub.setStudent(s);
        sub.setContent(content);
        sub.setStatus(status);
        sub.setMarksObtained(marks);
        sub.setFeedback(feedback);
        sub.setGradedBy(grader);
        if (grader != null) sub.setGradedAt(Instant.now());
        submisRepo.save(sub);
        return 1;
    }

    private int ensureMaterial(List<StudyMaterial> existing, Institution inst, Subject sub, User uploader,
                               String title, String desc, String type, String fileName, long sizeBytes) {
        if (sub == null || uploader == null) return 0;
        boolean exists = existing.stream().anyMatch(m -> title.equalsIgnoreCase(m.getTitle()));
        if (exists) return 0;
        StudyMaterial sm = new StudyMaterial();
        sm.setInstitution(inst);
        sm.setSubject(sub);
        sm.setSemester(sub.getSemester());
        sm.setUploadedBy(uploader);
        sm.setTitle(title);
        sm.setDescription(desc);
        sm.setMaterialType(type);
        sm.setFileName(fileName);
        sm.setFileSizeBytes(sizeBytes);
        matRepo.save(sm);
        return 1;
    }

    private int ensureNotification(User user, String title, String message, String category, String actionUrl) {
        if (user == null) return 0;
        boolean exists = notifRepo.findTop50ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .anyMatch(n -> title.equalsIgnoreCase(n.getTitle()));
        if (exists) return 0;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setCategory(category);
        n.setActionUrl(actionUrl);
        notifRepo.save(n);
        return 1;
    }

    private void seedMessage(Institution inst, User sender, User recipient, String subject, String body, boolean read) {
        if (sender == null || recipient == null) return;
        Message m = new Message();
        m.setInstitution(inst);
        m.setSender(sender);
        m.setRecipient(recipient);
        m.setSubject(subject);
        m.setBody(body);
        m.setRead(read);
        if (read) m.setReadAt(Instant.now());
        messageRepo.save(m);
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
        u.setRoles(new HashSet<>(Set.of(role)));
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
