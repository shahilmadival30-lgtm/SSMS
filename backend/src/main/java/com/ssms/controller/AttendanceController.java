package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import com.ssms.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/attendance")
@Tag(name = "Attendance", description = "Daily/subject-wise attendance marking, analytics, and low-attendance alerts")
public class AttendanceController {
    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final SectionRepository sectionRepository;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final StudentParentRepository studentParentRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public AttendanceController(AttendanceRepository attendanceRepository, StudentRepository studentRepository,
                                SubjectRepository subjectRepository, SectionRepository sectionRepository,
                                FacultyRepository facultyRepository, UserRepository userRepository,
                                StudentParentRepository studentParentRepository, AuditService auditService,
                                NotificationService notificationService) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.sectionRepository = sectionRepository;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.studentParentRepository = studentParentRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    public record AttendanceItem(@NotNull Long studentId, @NotNull String status, String remarks) {}
    public record BulkMarkReq(@NotNull Long subjectId, Long sectionId, @NotNull LocalDate date,
                              String sessionSlot, @NotEmpty List<AttendanceItem> records) {}

    @PostMapping("/mark")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional
    public ApiResponse<Map<String, Object>> markBulk(@Valid @RequestBody BulkMarkReq req) {
        Subject subject = subjectRepository.findById(req.subjectId()).orElseThrow(() -> AppException.notFound("Subject not found"));
        SecurityUtils.requireInstitutionId(subject.getInstitution().getId());
        Section section = req.sectionId() != null ? sectionRepository.findById(req.sectionId()).orElse(null) : null;
        User actor = userRepository.findById(SecurityUtils.currentUserId()).orElse(null);
        Faculty faculty = facultyRepository.findByUserIdAndDeletedFalse(SecurityUtils.currentUserId()).orElse(null);
        String slot = (req.sessionSlot() == null || req.sessionSlot().isBlank()) ? "SESSION_1" : req.sessionSlot().trim().toUpperCase();

        int savedCount = 0;
        int updatedCount = 0;
        for (AttendanceItem item : req.records()) {
            Student student = studentRepository.findById(item.studentId()).orElseThrow(() -> AppException.notFound("Student not found: " + item.studentId()));
            String st = item.status().trim().toUpperCase();
            if (!Set.of("PRESENT", "ABSENT", "LEAVE", "LATE").contains(st)) {
                throw AppException.badRequest("Invalid attendance status: " + st);
            }
            Optional<Attendance> existing = attendanceRepository
                    .findByStudentIdAndSubjectIdAndAttendanceDateAndSessionSlot(student.getId(), subject.getId(), req.date(), slot);
            Attendance a = existing.orElseGet(Attendance::new);
            boolean isUpdate = existing.isPresent();
            String prevStatus = isUpdate ? a.getStatus() : null;
            a.setInstitution(subject.getInstitution());
            a.setStudent(student);
            a.setSubject(subject);
            a.setSection(section != null ? section : student.getSection());
            a.setFaculty(faculty);
            a.setAttendanceDate(req.date());
            a.setSessionSlot(slot);
            a.setStatus(st);
            a.setRemarks(item.remarks());
            a.setMarkedBy(actor);
            attendanceRepository.save(a);
            if (isUpdate) {
                updatedCount++;
                auditService.log(subject.getInstitution().getId(), "UPDATE", "ATTENDANCE", String.valueOf(a.getId()),
                        "Updated " + student.getStudentCode() + " in " + subject.getCode() + " on " + req.date() + ": " + prevStatus + " -> " + st);
            } else {
                savedCount++;
            }
            if ("ABSENT".equals(st)) {
                notificationService.notify(student.getUser(), "Attendance Alert",
                        "Marked ABSENT for " + subject.getName() + " on " + req.date() + ".",
                        "ATTENDANCE", "/app/attendance");
            }
        }
        return ApiResponse.ok("Attendance saved", Map.of("created", savedCount, "updated", updatedCount, "date", req.date()));
    }

    @GetMapping("/sheet")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> getSheet(@RequestParam Long subjectId, @RequestParam LocalDate date) {
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(() -> AppException.notFound("Subject not found"));
        List<Student> roster = studentRepository.findByCourseIdAndSemesterIdAndDeletedFalse(
                subject.getCourse().getId(), subject.getSemester().getId());
        Map<Long, Attendance> byStudent = new HashMap<>();
        attendanceRepository.findBySubjectIdAndAttendanceDateOrderByStudentIdAsc(subjectId, date)
                .forEach(a -> byStudent.put(a.getStudent().getId(), a));
        return ApiResponse.ok(roster.stream().map(s -> {
            Attendance a = byStudent.get(s.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentId", s.getId());
            m.put("studentCode", s.getStudentCode());
            m.put("fullName", s.getUser().getFullName());
            m.put("status", a != null ? a.getStatus() : "PRESENT");
            m.put("marked", a != null);
            m.put("remarks", a != null && a.getRemarks() != null ? a.getRemarks() : "");
            return m;
        }).toList());
    }

    @GetMapping("/student/{studentId}")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> studentReport(@PathVariable Long studentId) {
        Student s = studentRepository.findById(studentId).orElseThrow(() -> AppException.notFound("Student not found"));
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("STUDENT") && !s.getUser().getId().equals(u.getId())) {
            throw AppException.forbidden("Access denied");
        }
        if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), s.getId())) {
            throw AppException.forbidden("Access denied");
        }
        long total = attendanceRepository.countTotalByStudent(studentId);
        long present = attendanceRepository.countPresentByStudent(studentId);
        double pct = total == 0 ? 0.0 : Math.round((present * 1000.0) / total) / 10.0;

        List<Map<String, Object>> bySubject = attendanceRepository.subjectSummaryForStudent(studentId).stream().map(row -> {
            long t = ((Number) row[3]).longValue();
            long p = ((Number) row[4]).longValue();
            double sp = t == 0 ? 0.0 : Math.round((p * 1000.0) / t) / 10.0;
            return Map.<String, Object>of(
                    "subjectId", row[0], "subjectCode", row[1], "subjectName", row[2],
                    "totalClasses", t, "attended", p, "percentage", sp, "lowAttendance", sp < 75.0 && t > 0
            );
        }).toList();

        List<Map<String, Object>> history = attendanceRepository.findByStudentIdOrderByAttendanceDateDesc(studentId).stream()
                .limit(60)
                .map(a -> Map.<String, Object>of(
                        "id", a.getId(), "date", a.getAttendanceDate(), "subjectCode", a.getSubject().getCode(),
                        "subjectName", a.getSubject().getName(), "status", a.getStatus(), "slot", a.getSessionSlot(),
                        "remarks", a.getRemarks() == null ? "" : a.getRemarks()
                )).toList();

        return ApiResponse.ok(Map.of(
                "studentId", s.getId(), "studentName", s.getUser().getFullName(), "studentCode", s.getStudentCode(),
                "totalClasses", total, "attended", present, "percentage", pct,
                "lowAttendanceAlert", pct < 75.0 && total > 0,
                "subjectSummary", bySubject, "history", history
        ));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> institutionSummary() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<Object[]> rows = instId != null ? attendanceRepository.studentSummaryForInstitution(instId) : List.of();
        List<Map<String, Object>> summaries = new ArrayList<>();
        List<Map<String, Object>> lowAlerts = new ArrayList<>();
        for (Object[] r : rows) {
            long total = ((Number) r[4]).longValue();
            long present = ((Number) r[5]).longValue();
            double pct = total == 0 ? 0.0 : Math.round((present * 1000.0) / total) / 10.0;
            Map<String, Object> item = Map.of(
                    "studentId", r[0], "studentCode", r[1], "studentName", r[2],
                    "departmentName", r[3], "totalClasses", total, "attended", present, "percentage", pct
            );
            summaries.add(item);
            if (pct < 75.0 && total > 0) lowAlerts.add(item);
        }
        return ApiResponse.ok(Map.of("students", summaries, "lowAttendanceAlerts", lowAlerts));
    }
}
