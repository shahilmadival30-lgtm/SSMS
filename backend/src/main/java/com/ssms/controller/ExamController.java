package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import com.ssms.service.GradingService;
import com.ssms.service.NotificationService;
import com.ssms.service.ReportExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/exams")
@Tag(name = "Examinations & Results", description = "Exams, subject scheduling, marks entry, SGPA/CGPA computation, publishing, and PDF marksheets")
public class ExamController {
    private final ExaminationRepository examRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final MarkRepository markRepository;
    private final ResultRepository resultRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final InstitutionRepository institutionRepository;
    private final UserRepository userRepository;
    private final StudentParentRepository studentParentRepository;
    private final GradingService gradingService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ReportExportService exportService;

    public ExamController(ExaminationRepository examRepository, ExamSubjectRepository examSubjectRepository,
                          MarkRepository markRepository, ResultRepository resultRepository,
                          StudentRepository studentRepository, SubjectRepository subjectRepository,
                          CourseRepository courseRepository, SemesterRepository semesterRepository,
                          AcademicYearRepository academicYearRepository, InstitutionRepository institutionRepository,
                          UserRepository userRepository, StudentParentRepository studentParentRepository,
                          GradingService gradingService, AuditService auditService,
                          NotificationService notificationService, ReportExportService exportService) {
        this.examRepository = examRepository;
        this.examSubjectRepository = examSubjectRepository;
        this.markRepository = markRepository;
        this.resultRepository = resultRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.academicYearRepository = academicYearRepository;
        this.institutionRepository = institutionRepository;
        this.userRepository = userRepository;
        this.studentParentRepository = studentParentRepository;
        this.gradingService = gradingService;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.exportService = exportService;
    }

    public record CreateExamReq(@NotBlank String name, @NotBlank String examType, Long courseId, Long semesterId,
                                @NotNull LocalDate startDate, @NotNull LocalDate endDate, String description) {}
    public record ExamSubjectReq(@NotNull Long subjectId, @NotNull LocalDate examDate, LocalTime startTime, LocalTime endTime,
                                 String roomNo, BigDecimal maxMarks, BigDecimal passingMarks) {}
    public record MarkEntryItem(@NotNull Long studentId, BigDecimal internalMarks, BigDecimal externalMarks,
                                BigDecimal assignmentMarks, boolean absent, String remarks) {}
    public record BulkMarksReq(@NotNull Long subjectId, @NotEmpty List<MarkEntryItem> marks) {}

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> list() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<Examination> list = instId != null ? examRepository.findByInstitutionIdOrderByStartDateDesc(instId)
                : examRepository.findAll();
        return ApiResponse.ok(list.stream().map(this::toExamMap).toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CreateExamReq req) {
        Long instId = SecurityUtils.currentInstitutionId();
        Institution inst = instId != null ? institutionRepository.findById(instId).orElseThrow()
                : institutionRepository.findByDeletedFalseOrderByNameAsc().stream().findFirst().orElseThrow();
        Examination e = new Examination();
        e.setInstitution(inst);
        e.setName(req.name().trim());
        e.setExamType(req.examType().trim().toUpperCase());
        e.setStartDate(req.startDate());
        e.setEndDate(req.endDate());
        e.setDescription(req.description());
        e.setStatus("SCHEDULED");
        if (req.courseId() != null) courseRepository.findById(req.courseId()).ifPresent(e::setCourse);
        if (req.semesterId() != null) semesterRepository.findById(req.semesterId()).ifPresent(e::setSemester);
        e.setAcademicYear(academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(null));
        Examination saved = examRepository.save(e);
        auditService.log(inst.getId(), "CREATE", "EXAMINATION", String.valueOf(saved.getId()), "Created exam " + saved.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Examination created", toExamMap(saved)));
    }

    @PostMapping("/{examId}/subjects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> addSubject(@PathVariable Long examId, @Valid @RequestBody ExamSubjectReq req) {
        Examination exam = examRepository.findById(examId).orElseThrow(() -> AppException.notFound("Examination not found"));
        Subject subject = subjectRepository.findById(req.subjectId()).orElseThrow(() -> AppException.notFound("Subject not found"));
        ExamSubject es = examSubjectRepository.findByExaminationIdAndSubjectId(examId, subject.getId()).orElseGet(ExamSubject::new);
        es.setExamination(exam);
        es.setSubject(subject);
        es.setExamDate(req.examDate());
        es.setStartTime(req.startTime());
        es.setEndTime(req.endTime());
        es.setRoomNo(req.roomNo());
        es.setMaxMarks(req.maxMarks() == null ? BigDecimal.valueOf(100) : req.maxMarks());
        es.setPassingMarks(req.passingMarks() == null ? BigDecimal.valueOf(40) : req.passingMarks());
        ExamSubject saved = examSubjectRepository.save(es);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Exam subject scheduled", Map.of("id", saved.getId(), "subjectCode", subject.getCode())));
    }

    @PostMapping("/{examId}/marks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional
    public ApiResponse<Map<String, Object>> enterMarks(@PathVariable Long examId, @Valid @RequestBody BulkMarksReq req) {
        Examination exam = examRepository.findById(examId).orElseThrow(() -> AppException.notFound("Examination not found"));
        SecurityUtils.requireInstitutionId(exam.getInstitution().getId());
        ExamSubject es = examSubjectRepository.findByExaminationIdAndSubjectId(examId, req.subjectId())
                .orElseThrow(() -> AppException.badRequest("Subject is not scheduled for this examination"));
        User actor = userRepository.findById(SecurityUtils.currentUserId()).orElse(null);

        int count = 0;
        for (MarkEntryItem item : req.marks()) {
            Student student = studentRepository.findById(item.studentId()).orElseThrow(() -> AppException.notFound("Student not found"));
            BigDecimal internal = item.internalMarks() == null ? BigDecimal.ZERO : item.internalMarks();
            BigDecimal external = item.externalMarks() == null ? BigDecimal.ZERO : item.externalMarks();
            BigDecimal assign = item.assignmentMarks() == null ? BigDecimal.ZERO : item.assignmentMarks();
            if (internal.compareTo(BigDecimal.ZERO) < 0 || external.compareTo(BigDecimal.ZERO) < 0 || assign.compareTo(BigDecimal.ZERO) < 0) {
                throw AppException.badRequest("Marks cannot be negative");
            }
            BigDecimal total = item.absent() ? BigDecimal.ZERO : internal.add(external).add(assign);
            if (total.compareTo(es.getMaxMarks()) > 0) {
                throw AppException.badRequest("Total marks (" + total + ") exceed maximum permitted (" + es.getMaxMarks() + ") for " + student.getStudentCode());
            }
            BigDecimal pct = item.absent() ? BigDecimal.ZERO : gradingService.calculatePercentage(total, es.getMaxMarks());
            GradingService.GradeOutcome outcome = gradingService.resolveGrade(exam.getInstitution().getId(), pct, item.absent());

            Mark m = markRepository.findByExaminationIdAndSubjectIdAndStudentId(examId, req.subjectId(), student.getId())
                    .orElseGet(Mark::new);
            m.setExamination(exam);
            m.setExamSubject(es);
            m.setStudent(student);
            m.setSubject(es.getSubject());
            m.setInternalMarks(internal);
            m.setExternalMarks(external);
            m.setAssignmentMarks(assign);
            m.setTotalMarks(total);
            m.setPercentage(pct);
            m.setGrade(outcome.letter());
            m.setGradePoint(outcome.gradePoint());
            m.setAbsent(item.absent());
            m.setRemarks(item.remarks());
            m.setEnteredBy(actor);
            markRepository.save(m);
            count++;
        }
        auditService.log(exam.getInstitution().getId(), "MARKS_ENTRY", "EXAMINATION", String.valueOf(examId),
                "Entered marks for " + count + " students in subject " + es.getSubject().getCode());
        return ApiResponse.ok("Marks saved and graded", Map.of("count", count, "subjectCode", es.getSubject().getCode()));
    }

    @GetMapping("/{examId}/marks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listMarks(@PathVariable Long examId, @RequestParam(required = false) Long subjectId) {
        List<Mark> list = subjectId != null
                ? markRepository.findByExaminationIdAndSubjectId(examId, subjectId)
                : markRepository.findByExaminationId(examId);
        return ApiResponse.ok(list.stream().map(m -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", m.getId());
            map.put("studentId", m.getStudent().getId());
            map.put("studentCode", m.getStudent().getStudentCode());
            map.put("studentName", m.getStudent().getUser().getFullName());
            map.put("subjectId", m.getSubject().getId());
            map.put("subjectCode", m.getSubject().getCode());
            map.put("internalMarks", m.getInternalMarks());
            map.put("externalMarks", m.getExternalMarks());
            map.put("assignmentMarks", m.getAssignmentMarks());
            map.put("totalMarks", m.getTotalMarks());
            map.put("maxMarks", m.getExamSubject().getMaxMarks());
            map.put("percentage", m.getPercentage());
            map.put("grade", m.getGrade());
            map.put("gradePoint", m.getGradePoint());
            map.put("absent", m.isAbsent());
            return map;
        }).toList());
    }

    @PostMapping("/{examId}/publish")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> publishResults(@PathVariable Long examId) {
        Examination exam = examRepository.findById(examId).orElseThrow(() -> AppException.notFound("Examination not found"));
        SecurityUtils.requireInstitutionId(exam.getInstitution().getId());
        List<Mark> allMarks = markRepository.findByExaminationId(examId);
        if (allMarks.isEmpty()) {
            throw AppException.badRequest("Cannot publish results: no marks have been entered yet");
        }
        Map<Long, List<Mark>> byStudent = new HashMap<>();
        for (Mark m : allMarks) {
            byStudent.computeIfAbsent(m.getStudent().getId(), k -> new ArrayList<>()).add(m);
        }

        int publishedCount = 0;
        for (Map.Entry<Long, List<Mark>> entry : byStudent.entrySet()) {
            List<Mark> marks = entry.getValue();
            Student s = marks.get(0).getStudent();
            BigDecimal obtained = BigDecimal.ZERO;
            BigDecimal max = BigDecimal.ZERO;
            BigDecimal totalCredits = BigDecimal.ZERO;
            BigDecimal earnedCredits = BigDecimal.ZERO;
            boolean anyFail = false;
            List<GradingService.CreditGrade> cgList = new ArrayList<>();

            for (Mark m : marks) {
                BigDecimal cr = m.getSubject().getCredits();
                obtained = obtained.add(m.getTotalMarks());
                max = max.add(m.getExamSubject().getMaxMarks());
                totalCredits = totalCredits.add(cr);
                cgList.add(new GradingService.CreditGrade(cr, m.getGradePoint()));
                if (!m.isAbsent() && m.getTotalMarks().compareTo(m.getExamSubject().getPassingMarks()) >= 0) {
                    earnedCredits = earnedCredits.add(cr);
                } else {
                    anyFail = true;
                }
            }

            BigDecimal pct = gradingService.calculatePercentage(obtained, max);
            BigDecimal sgpa = gradingService.calculateWeightedGpa(cgList);

            Result res = resultRepository.findByExaminationIdAndStudentId(examId, s.getId()).orElseGet(Result::new);
            res.setInstitution(exam.getInstitution());
            res.setExamination(exam);
            res.setStudent(s);
            res.setSemester(exam.getSemester() != null ? exam.getSemester() : s.getSemester());
            res.setTotalCredits(totalCredits);
            res.setEarnedCredits(earnedCredits);
            res.setTotalObtained(obtained);
            res.setTotalMaximum(max);
            res.setPercentage(pct);
            res.setSgpa(sgpa);

            // Calculate cumulative CGPA across all published results for this student
            List<Result> prior = resultRepository.findByStudentIdAndPublishedTrueOrderByPublishedAtDesc(s.getId()).stream()
                    .filter(r -> !r.getExamination().getId().equals(examId)).toList();
            List<GradingService.CreditGrade> allCg = new ArrayList<>();
            allCg.add(new GradingService.CreditGrade(totalCredits, sgpa));
            prior.forEach(p -> allCg.add(new GradingService.CreditGrade(p.getTotalCredits(), p.getSgpa())));
            res.setCgpa(gradingService.calculateWeightedGpa(allCg));

            res.setResultStatus(anyFail ? "FAIL" : "PASS");
            res.setPublished(true);
            res.setPublishedAt(Instant.now());
            resultRepository.save(res);
            publishedCount++;

            notificationService.notify(s.getUser(), "Exam Result Published",
                    "Results for " + exam.getName() + " are now available. SGPA: " + sgpa,
                    "RESULT", "/app/exams");
        }
        exam.setStatus("PUBLISHED");
        exam.setPublishedAt(Instant.now());
        examRepository.save(exam);
        auditService.log(exam.getInstitution().getId(), "PUBLISH", "RESULT", String.valueOf(examId),
                "Published " + publishedCount + " results for " + exam.getName());
        return ApiResponse.ok("Results published", Map.of("examId", examId, "publishedCount", publishedCount));
    }

    @GetMapping("/results/student/{studentId}")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> studentResults(@PathVariable Long studentId) {
        Student s = studentRepository.findById(studentId).orElseThrow(() -> AppException.notFound("Student not found"));
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("STUDENT") && !s.getUser().getId().equals(u.getId())) throw AppException.forbidden("Access denied");
        if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), studentId)) throw AppException.forbidden("Access denied");
        return ApiResponse.ok(resultRepository.findByStudentIdAndPublishedTrueOrderByPublishedAtDesc(studentId).stream().map(this::toResultMap).toList());
    }

    @GetMapping("/{examId}/results")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> examResults(@PathVariable Long examId) {
        return ApiResponse.ok(resultRepository.findByExaminationIdOrderByPercentageDesc(examId).stream().map(this::toResultMap).toList());
    }

    @GetMapping("/results/{resultId}/marksheet/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> downloadMarksheet(@PathVariable Long resultId) {
        Result r = resultRepository.findById(resultId).orElseThrow(() -> AppException.notFound("Result not found"));
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("STUDENT") && !r.getStudent().getUser().getId().equals(u.getId())) throw AppException.forbidden("Access denied");
        if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), r.getStudent().getId())) throw AppException.forbidden("Access denied");

        List<Mark> marks = markRepository.findByExaminationIdAndStudentId(r.getExamination().getId(), r.getStudent().getId());
        List<String[]> kv = List.of(
                new String[]{"Student Name", r.getStudent().getUser().getFullName()},
                new String[]{"Student ID", r.getStudent().getStudentCode()},
                new String[]{"Examination", r.getExamination().getName()},
                new String[]{"Course", r.getStudent().getCourse().getName()},
                new String[]{"Percentage / SGPA / CGPA", r.getPercentage() + "%  |  SGPA: " + r.getSgpa() + "  |  CGPA: " + r.getCgpa()},
                new String[]{"Final Status", r.getResultStatus()}
        );
        List<String> th = List.of("Subject Code", "Subject Name", "Credits", "Internal", "External", "Assign.", "Total", "Grade");
        List<List<String>> rows = marks.stream().map(m -> List.of(
                m.getSubject().getCode(), m.getSubject().getName(), m.getSubject().getCredits().toPlainString(),
                m.getInternalMarks().toPlainString(), m.getExternalMarks().toPlainString(), m.getAssignmentMarks().toPlainString(),
                m.getTotalMarks() + "/" + m.getExamSubject().getMaxMarks(), m.getGrade()
        )).toList();

        byte[] pdf = exportService.buildDocumentPdf(
                r.getInstitution().getName(), "Official Statement of Marks",
                kv, th, rows, "System-generated marksheet from Smart Student Management System."
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=marksheet-" + r.getStudent().getStudentCode() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private Map<String, Object> toExamMap(Examination e) {
        List<Map<String, Object>> subjects = examSubjectRepository.findByExaminationIdOrderByExamDateAsc(e.getId()).stream()
                .map(es -> Map.<String, Object>of(
                        "id", es.getId(), "subjectId", es.getSubject().getId(), "subjectCode", es.getSubject().getCode(),
                        "subjectName", es.getSubject().getName(), "examDate", es.getExamDate(),
                        "maxMarks", es.getMaxMarks(), "passingMarks", es.getPassingMarks(),
                        "roomNo", es.getRoomNo() == null ? "" : es.getRoomNo()
                )).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("name", e.getName());
        m.put("examType", e.getExamType());
        m.put("startDate", e.getStartDate());
        m.put("endDate", e.getEndDate());
        m.put("status", e.getStatus());
        m.put("courseName", e.getCourse() != null ? e.getCourse().getName() : "All");
        m.put("semesterName", e.getSemester() != null ? e.getSemester().getName() : "All");
        m.put("subjects", subjects);
        m.put("publishedAt", e.getPublishedAt());
        return m;
    }

    private Map<String, Object> toResultMap(Result r) {
        List<Map<String, Object>> subjectMarks = markRepository
                .findByExaminationIdAndStudentId(r.getExamination().getId(), r.getStudent().getId()).stream()
                .map(m -> Map.<String, Object>of(
                        "subjectCode", m.getSubject().getCode(), "subjectName", m.getSubject().getName(),
                        "credits", m.getSubject().getCredits(), "totalMarks", m.getTotalMarks(),
                        "maxMarks", m.getExamSubject().getMaxMarks(), "grade", m.getGrade(), "gradePoint", m.getGradePoint()
                )).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("examinationId", r.getExamination().getId());
        m.put("examinationName", r.getExamination().getName());
        m.put("studentId", r.getStudent().getId());
        m.put("studentCode", r.getStudent().getStudentCode());
        m.put("studentName", r.getStudent().getUser().getFullName());
        m.put("totalObtained", r.getTotalObtained());
        m.put("totalMaximum", r.getTotalMaximum());
        m.put("percentage", r.getPercentage());
        m.put("sgpa", r.getSgpa());
        m.put("cgpa", r.getCgpa());
        m.put("totalCredits", r.getTotalCredits());
        m.put("earnedCredits", r.getEarnedCredits());
        m.put("resultStatus", r.getResultStatus());
        m.put("publishedAt", r.getPublishedAt());
        m.put("subjects", subjectMarks);
        return m;
    }
}
