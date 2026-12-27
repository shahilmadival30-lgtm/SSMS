package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.FileStorageService;
import com.ssms.service.ReportExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Dashboards, Reports & Files", description = "Role-specific live analytics, PDF/Excel reports, and file serving")
public class DashboardAndReportController {
    private final InstitutionRepository institutionRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final ParentRepository parentRepository;
    private final StudentParentRepository studentParentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExaminationRepository examRepository;
    private final ResultRepository resultRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final AssignmentRepository assignmentRepository;
    private final AnnouncementRepository announcementRepository;
    private final TimetableRepository timetableRepository;
    private final AuditLogRepository auditLogRepository;
    private final ReportExportService exportService;
    private final FileStorageService storageService;

    public DashboardAndReportController(InstitutionRepository institutionRepository, UserRepository userRepository,
                                        DepartmentRepository departmentRepository, CourseRepository courseRepository,
                                        SubjectRepository subjectRepository, StudentRepository studentRepository,
                                        FacultyRepository facultyRepository, ParentRepository parentRepository,
                                        StudentParentRepository studentParentRepository, AttendanceRepository attendanceRepository,
                                        ExaminationRepository examRepository, ResultRepository resultRepository,
                                        StudentFeeRepository studentFeeRepository, AssignmentRepository assignmentRepository,
                                        AnnouncementRepository announcementRepository, TimetableRepository timetableRepository,
                                        AuditLogRepository auditLogRepository, ReportExportService exportService,
                                        FileStorageService storageService) {
        this.institutionRepository = institutionRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.parentRepository = parentRepository;
        this.studentParentRepository = studentParentRepository;
        this.attendanceRepository = attendanceRepository;
        this.examRepository = examRepository;
        this.resultRepository = resultRepository;
        this.studentFeeRepository = studentFeeRepository;
        this.assignmentRepository = assignmentRepository;
        this.announcementRepository = announcementRepository;
        this.timetableRepository = timetableRepository;
        this.auditLogRepository = auditLogRepository;
        this.exportService = exportService;
        this.storageService = storageService;
    }

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> dashboard() {
        CustomUserDetails u = SecurityUtils.currentUser();
        Map<String, Object> data = new LinkedHashMap<>();
        String primaryRole = u.hasRole("SUPER_ADMIN") ? "SUPER_ADMIN"
                : u.hasRole("ADMIN") ? "ADMIN"
                : u.hasRole("PRINCIPAL") ? "PRINCIPAL"
                : u.hasRole("HOD") ? "HOD"
                : u.hasRole("TEACHER") ? "TEACHER"
                : u.hasRole("PARENT") ? "PARENT" : "STUDENT";
        data.put("role", primaryRole);

        if ("SUPER_ADMIN".equals(primaryRole)) {
            data.put("totalInstitutions", institutionRepository.countByDeletedFalse());
            data.put("activeInstitutions", institutionRepository.countByDeletedFalseAndStatus("ACTIVE"));
            data.put("totalUsers", userRepository.countByDeletedFalse());
            data.put("totalStudents", studentRepository.countByDeletedFalse());
            data.put("totalFeesCollected", studentFeeRepository.sumAllPaid());
            data.put("totalFeesPending", studentFeeRepository.sumAllPending());
            data.put("institutions", institutionRepository.findByDeletedFalseOrderByNameAsc().stream().map(i -> Map.<String, Object>of(
                    "id", i.getId(), "code", i.getCode(), "name", i.getName(),
                    "city", i.getCity() == null ? "" : i.getCity(), "status", i.getStatus(),
                    "students", studentRepository.countByInstitutionIdAndDeletedFalse(i.getId()),
                    "faculty", facultyRepository.countByInstitutionIdAndDeletedFalse(i.getId())
            )).toList());
            data.put("recentActivity", auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10)).getContent());
            return ApiResponse.ok(data);
        }

        Long instId = u.getInstitutionId();
        List<Map<String, Object>> announcements = announcementRepository
                .findByInstitutionIdOrderByPinnedDescCreatedAtDesc(instId).stream().limit(5)
                .map(a -> Map.<String, Object>of("id", a.getId(), "title", a.getTitle(),
                        "priority", a.getPriority(), "audience", a.getAudience(), "createdAt", a.getCreatedAt())).toList();
        data.put("recentAnnouncements", announcements);

        if ("STUDENT".equals(primaryRole)) {
            Student s = studentRepository.findByUserIdAndDeletedFalse(u.getId()).orElse(null);
            if (s != null) {
                long total = attendanceRepository.countTotalByStudent(s.getId());
                long present = attendanceRepository.countPresentByStudent(s.getId());
                double pct = total == 0 ? 0.0 : Math.round((present * 1000.0) / total) / 10.0;
                List<Result> results = resultRepository.findByStudentIdAndPublishedTrueOrderByPublishedAtDesc(s.getId());
                BigDecimal pendingFee = studentFeeRepository.findByStudentIdOrderByDueDateAsc(s.getId()).stream()
                        .map(StudentFee::getPendingAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                data.put("studentCode", s.getStudentCode());
                data.put("courseName", s.getCourse().getName());
                data.put("semesterName", s.getSemester() != null ? s.getSemester().getName() : "-");
                data.put("attendancePercentage", pct);
                data.put("latestCgpa", results.isEmpty() ? BigDecimal.ZERO : results.get(0).getCgpa());
                data.put("pendingFee", pendingFee);
                data.put("activeAssignments", assignmentRepository.countByInstitutionIdAndStatus(instId, "ACTIVE"));
                data.put("recentResults", results.stream().limit(5).map(r -> Map.<String, Object>of(
                        "examinationName", r.getExamination().getName(), "percentage", r.getPercentage(),
                        "sgpa", r.getSgpa(), "status", r.getResultStatus())).toList());
                data.put("attendanceBySubject", attendanceRepository.subjectSummaryForStudent(s.getId()).stream().map(row -> {
                    long t = ((Number) row[3]).longValue();
                    long p = ((Number) row[4]).longValue();
                    return Map.<String, Object>of("subject", row[1], "percentage", t == 0 ? 0 : Math.round((p * 1000.0) / t) / 10.0);
                }).toList());
            }
            return ApiResponse.ok(data);
        }

        if ("PARENT".equals(primaryRole)) {
            Parent parent = parentRepository.findByUserId(u.getId()).orElse(null);
            List<Map<String, Object>> children = parent == null ? List.of()
                    : studentParentRepository.findByParentId(parent.getId()).stream().map(sp -> {
                Student s = sp.getStudent();
                long total = attendanceRepository.countTotalByStudent(s.getId());
                long present = attendanceRepository.countPresentByStudent(s.getId());
                double pct = total == 0 ? 0.0 : Math.round((present * 1000.0) / total) / 10.0;
                List<Result> results = resultRepository.findByStudentIdAndPublishedTrueOrderByPublishedAtDesc(s.getId());
                BigDecimal pending = studentFeeRepository.findByStudentIdOrderByDueDateAsc(s.getId()).stream()
                        .map(StudentFee::getPendingAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                return Map.<String, Object>of(
                        "id", s.getId(), "studentCode", s.getStudentCode(), "fullName", s.getUser().getFullName(),
                        "courseName", s.getCourse().getName(), "departmentName", s.getDepartment().getName(),
                        "attendancePercentage", pct, "cgpa", results.isEmpty() ? BigDecimal.ZERO : results.get(0).getCgpa(),
                        "pendingFee", pending, "relationship", sp.getRelationship()
                );
            }).toList();
            data.put("children", children);
            return ApiResponse.ok(data);
        }

        // Staff dashboards: ADMIN, PRINCIPAL, HOD, TEACHER
        long attTotal = attendanceRepository.countTotalByInstitution(instId);
        long attPresent = attendanceRepository.countPresentByInstitution(instId);
        double attPct = attTotal == 0 ? 0.0 : Math.round((attPresent * 1000.0) / attTotal) / 10.0;

        data.put("totalStudents", studentRepository.countByInstitutionIdAndDeletedFalse(instId));
        data.put("totalFaculty", facultyRepository.countByInstitutionIdAndDeletedFalse(instId));
        data.put("totalDepartments", departmentRepository.countByInstitutionIdAndDeletedFalse(instId));
        data.put("totalCourses", courseRepository.countByInstitutionIdAndDeletedFalse(instId));
        data.put("totalSubjects", subjectRepository.countByInstitutionIdAndDeletedFalse(instId));
        data.put("totalExams", examRepository.countByInstitutionId(instId));
        data.put("attendancePercentage", attPct);
        data.put("feesCollected", studentFeeRepository.sumPaidByInstitution(instId));
        data.put("feesPending", studentFeeRepository.sumPendingByInstitution(instId));
        data.put("activeAssignments", assignmentRepository.countByInstitutionIdAndStatus(instId, "ACTIVE"));

        List<Map<String, Object>> deptBreakdown = departmentRepository.findByInstitutionIdAndDeletedFalseOrderByNameAsc(instId)
                .stream().map(d -> {
                    long dt = attendanceRepository.countTotalByDepartment(d.getId());
                    long dp = attendanceRepository.countPresentByDepartment(d.getId());
                    return Map.<String, Object>of(
                            "department", d.getCode(), "name", d.getName(),
                            "students", studentRepository.countByDepartmentIdAndDeletedFalse(d.getId()),
                            "faculty", facultyRepository.countByDepartmentIdAndDeletedFalse(d.getId()),
                            "attendance", dt == 0 ? 0 : Math.round((dp * 1000.0) / dt) / 10.0
                    );
                }).toList();
        data.put("departmentBreakdown", deptBreakdown);

        long pubTotal = resultRepository.countByInstitutionIdAndPublishedTrue(instId);
        long pubPass = resultRepository.countByInstitutionIdAndPublishedTrueAndResultStatus(instId, "PASS");
        data.put("passRate", pubTotal == 0 ? 0.0 : Math.round((pubPass * 1000.0) / pubTotal) / 10.0);
        data.put("publishedResultsCount", pubTotal);

        if ("TEACHER".equals(primaryRole)) {
            facultyRepository.findByUserIdAndDeletedFalse(u.getId()).ifPresent(f -> {
                data.put("todayClasses", timetableRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(f.getId()).stream()
                        .limit(8).map(t -> Map.<String, Object>of(
                                "day", t.getDayOfWeek(), "time", t.getStartTime() + "-" + t.getEndTime(),
                                "subject", t.getSubject().getName(), "room", t.getClassroom().getRoomNumber(),
                                "section", t.getSection().getName())).toList());
                data.put("pendingAssignments", assignmentRepository.countByFacultyIdAndStatus(f.getId(), "ACTIVE"));
            });
        }
        data.put("recentActivity", auditLogRepository.findByInstitutionIdOrderByCreatedAtDesc(instId, PageRequest.of(0, 8)).getContent());
        return ApiResponse.ok(data);
    }

    @GetMapping("/reports/{type}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String type,
            @RequestParam(defaultValue = "pdf") String format
    ) {
        Long instId = SecurityUtils.currentInstitutionId();
        String title;
        List<String> headers;
        List<List<String>> rows;

        switch (type.toLowerCase()) {
            case "students" -> {
                title = "Student Directory Report";
                headers = List.of("Student ID", "Name", "Email", "Department", "Course", "Semester", "Status");
                rows = studentRepository.findByInstitutionIdAndDeletedFalseOrderByStudentCodeAsc(instId).stream()
                        .map(s -> List.of(s.getStudentCode(), s.getUser().getFullName(), s.getUser().getEmail(),
                                s.getDepartment().getName(), s.getCourse().getName(),
                                s.getSemester() != null ? s.getSemester().getName() : "-", s.getStatus())).toList();
            }
            case "faculty" -> {
                title = "Faculty Directory Report";
                headers = List.of("Faculty ID", "Name", "Department", "Designation", "Qualification", "Status");
                rows = facultyRepository.findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(instId).stream()
                        .map(f -> List.of(f.getFacultyCode(), f.getUser().getFullName(), f.getDepartment().getName(),
                                f.getDesignation(), f.getQualification() == null ? "-" : f.getQualification(), f.getStatus())).toList();
            }
            case "attendance" -> {
                title = "Attendance Analytics Report";
                headers = List.of("Student ID", "Student Name", "Department", "Total Classes", "Attended", "Percentage");
                rows = attendanceRepository.studentSummaryForInstitution(instId).stream().map(r -> {
                    long t = ((Number) r[4]).longValue();
                    long p = ((Number) r[5]).longValue();
                    double pct = t == 0 ? 0 : Math.round((p * 1000.0) / t) / 10.0;
                    return List.of(String.valueOf(r[1]), String.valueOf(r[2]), String.valueOf(r[3]),
                            String.valueOf(t), String.valueOf(p), pct + "%");
                }).toList();
            }
            case "fees" -> {
                title = "Fee Collection & Pending Dues Report";
                headers = List.of("Student ID", "Student", "Fee Plan", "Net Amount", "Paid", "Pending", "Status");
                rows = studentFeeRepository.findByInstitutionIdOrderByCreatedAtDesc(instId).stream()
                        .map(f -> List.of(f.getStudent().getStudentCode(), f.getStudent().getUser().getFullName(),
                                f.getFeeStructure().getName(), f.getNetAmount().toPlainString(),
                                f.getPaidAmount().toPlainString(), f.getPendingAmount().toPlainString(), f.getStatus())).toList();
            }
            case "results" -> {
                title = "Examination Results Report";
                headers = List.of("Examination", "Student ID", "Student", "Percentage", "SGPA", "CGPA", "Status");
                rows = resultRepository.findByInstitutionIdAndPublishedTrue(instId).stream()
                        .map(r -> List.of(r.getExamination().getName(), r.getStudent().getStudentCode(),
                                r.getStudent().getUser().getFullName(), r.getPercentage() + "%",
                                r.getSgpa().toPlainString(), r.getCgpa().toPlainString(), r.getResultStatus())).toList();
            }
            default -> {
                title = "Department Summary Report";
                headers = List.of("Code", "Department", "HOD", "Students", "Faculty", "Status");
                rows = departmentRepository.findByInstitutionIdAndDeletedFalseOrderByNameAsc(instId).stream()
                        .map(d -> List.of(d.getCode(), d.getName(),
                                d.getHodUser() != null ? d.getHodUser().getFullName() : "Unassigned",
                                String.valueOf(studentRepository.countByDepartmentIdAndDeletedFalse(d.getId())),
                                String.valueOf(facultyRepository.countByDepartmentIdAndDeletedFalse(d.getId())),
                                d.getStatus())).toList();
            }
        }

        if ("excel".equalsIgnoreCase(format) || "xlsx".equalsIgnoreCase(format)) {
            byte[] xlsx = exportService.buildExcel(type, headers, rows);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + type + "-report.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(xlsx);
        }
        byte[] pdf = exportService.buildPdfTable(title, "Generated by Smart Student Management System", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + type + "-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/files/**")
    public ResponseEntity<Resource> serveFile(HttpServletRequest request) {
        String path = request.getRequestURI().replaceFirst("^/api/v1/files/", "");
        Resource res = storageService.loadAsResource(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + res.getFilename() + "\"")
                .body(res);
    }
}
