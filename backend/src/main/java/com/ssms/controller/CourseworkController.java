package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.FileStorageService;
import com.ssms.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/coursework")
@Tag(name = "Assignments & Study Materials", description = "Assignments, submissions, evaluation, and study materials")
public class CourseworkController {
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final SubjectRepository subjectRepository;
    private final SectionRepository sectionRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final FileStorageService storageService;
    private final NotificationService notificationService;

    public CourseworkController(AssignmentRepository assignmentRepository, SubmissionRepository submissionRepository,
                                StudyMaterialRepository studyMaterialRepository, SubjectRepository subjectRepository,
                                SectionRepository sectionRepository, FacultyRepository facultyRepository,
                                StudentRepository studentRepository, UserRepository userRepository,
                                FileStorageService storageService, NotificationService notificationService) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.studyMaterialRepository = studyMaterialRepository;
        this.subjectRepository = subjectRepository;
        this.sectionRepository = sectionRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.notificationService = notificationService;
    }

    public record AssignmentReq(@NotNull Long subjectId, Long sectionId, @NotBlank String title,
                                String description, @NotNull Instant dueDate, BigDecimal maxMarks) {}
    public record SubmitReq(String content) {}
    public record GradeReq(@NotNull BigDecimal marksObtained, String feedback) {}
    public record MaterialReq(@NotNull Long subjectId, @NotBlank String title, String description, String materialType) {}

    @GetMapping("/assignments")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listAssignments(@RequestParam(required = false) Long subjectId) {
        CustomUserDetails u = SecurityUtils.currentUser();
        List<Assignment> list;
        if (subjectId != null) {
            list = assignmentRepository.findBySubjectIdOrderByDueDateDesc(subjectId);
        } else {
            Long instId = SecurityUtils.currentInstitutionId();
            list = instId != null ? assignmentRepository.findByInstitutionIdOrderByDueDateDesc(instId) : assignmentRepository.findAll();
        }
        Long studentId = u.hasRole("STUDENT")
                ? studentRepository.findByUserIdAndDeletedFalse(u.getId()).map(Student::getId).orElse(null)
                : null;
        return ApiResponse.ok(list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("title", a.getTitle());
            m.put("description", a.getDescription());
            m.put("subjectId", a.getSubject().getId());
            m.put("subjectCode", a.getSubject().getCode());
            m.put("subjectName", a.getSubject().getName());
            m.put("facultyName", a.getFaculty().getUser().getFullName());
            m.put("dueDate", a.getDueDate());
            m.put("maxMarks", a.getMaxMarks());
            m.put("status", a.getStatus());
            m.put("attachmentUrl", a.getAttachmentUrl());
            m.put("attachmentName", a.getAttachmentName());
            m.put("submissionCount", submissionRepository.countByAssignmentId(a.getId()));
            if (studentId != null) {
                submissionRepository.findByAssignmentIdAndStudentId(a.getId(), studentId).ifPresent(sub -> {
                    m.put("mySubmissionStatus", sub.getStatus());
                    m.put("myMarks", sub.getMarksObtained());
                    m.put("myFeedback", sub.getFeedback());
                });
            }
            return m;
        }).toList());
    }

    @PostMapping("/assignments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createAssignment(@Valid @RequestBody AssignmentReq req) {
        Subject subject = subjectRepository.findById(req.subjectId()).orElseThrow(() -> AppException.notFound("Subject not found"));
        Faculty faculty = facultyRepository.findByUserIdAndDeletedFalse(SecurityUtils.currentUserId())
                .orElseGet(() -> facultyRepository.findByInstitutionIdAndDeletedFalseOrderByFacultyCodeAsc(subject.getInstitution().getId())
                        .stream().findFirst().orElseThrow(() -> AppException.badRequest("No faculty profile found")));

        Assignment a = new Assignment();
        a.setInstitution(subject.getInstitution());
        a.setSubject(subject);
        if (req.sectionId() != null) sectionRepository.findById(req.sectionId()).ifPresent(a::setSection);
        a.setFaculty(faculty);
        a.setTitle(req.title().trim());
        a.setDescription(req.description());
        a.setDueDate(req.dueDate());
        a.setMaxMarks(req.maxMarks() == null ? BigDecimal.TEN : req.maxMarks());
        a.setStatus("ACTIVE");
        Assignment saved = assignmentRepository.save(a);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Assignment created", Map.of("id", saved.getId(), "title", saved.getTitle())));
    }

    @PostMapping("/assignments/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ApiResponse<Map<String, Object>> submit(@PathVariable Long id,
                                                   @RequestParam(required = false) String content,
                                                   @RequestParam(required = false) MultipartFile file) {
        Assignment a = assignmentRepository.findById(id).orElseThrow(() -> AppException.notFound("Assignment not found"));
        Student s = studentRepository.findByUserIdAndDeletedFalse(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("Student profile not found"));

        Submission sub = submissionRepository.findByAssignmentIdAndStudentId(id, s.getId()).orElseGet(Submission::new);
        sub.setAssignment(a);
        sub.setStudent(s);
        sub.setContent(content);
        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile stored = storageService.store(file, "submissions");
            sub.setAttachmentUrl("/api/v1/files/" + stored.storagePath());
            sub.setAttachmentName(stored.originalName());
        }
        sub.setSubmittedAt(Instant.now());
        sub.setStatus(Instant.now().isAfter(a.getDueDate()) ? "LATE" : "SUBMITTED");
        Submission saved = submissionRepository.save(sub);
        return ApiResponse.ok("Assignment submitted", Map.of("id", saved.getId(), "status", saved.getStatus()));
    }

    @GetMapping("/assignments/{id}/submissions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> submissions(@PathVariable Long id) {
        return ApiResponse.ok(submissionRepository.findByAssignmentIdOrderBySubmittedAtDesc(id).stream().map(sub -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", sub.getId());
            m.put("studentId", sub.getStudent().getId());
            m.put("studentCode", sub.getStudent().getStudentCode());
            m.put("studentName", sub.getStudent().getUser().getFullName());
            m.put("content", sub.getContent());
            m.put("attachmentUrl", sub.getAttachmentUrl());
            m.put("attachmentName", sub.getAttachmentName());
            m.put("submittedAt", sub.getSubmittedAt());
            m.put("status", sub.getStatus());
            m.put("marksObtained", sub.getMarksObtained());
            m.put("feedback", sub.getFeedback());
            return m;
        }).toList());
    }

    @PostMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional
    public ApiResponse<Map<String, Object>> grade(@PathVariable Long submissionId, @Valid @RequestBody GradeReq req) {
        Submission sub = submissionRepository.findById(submissionId).orElseThrow(() -> AppException.notFound("Submission not found"));
        if (req.marksObtained().compareTo(BigDecimal.ZERO) < 0 || req.marksObtained().compareTo(sub.getAssignment().getMaxMarks()) > 0) {
            throw AppException.badRequest("Marks must be between 0 and " + sub.getAssignment().getMaxMarks());
        }
        sub.setMarksObtained(req.marksObtained());
        sub.setFeedback(req.feedback());
        sub.setStatus("GRADED");
        sub.setGradedAt(Instant.now());
        userRepository.findById(SecurityUtils.currentUserId()).ifPresent(sub::setGradedBy);
        submissionRepository.save(sub);
        notificationService.notify(sub.getStudent().getUser(), "Assignment Graded",
                "Your submission for '" + sub.getAssignment().getTitle() + "' received " + req.marksObtained() + "/" + sub.getAssignment().getMaxMarks(),
                "ASSIGNMENT", "/app/assignments");
        return ApiResponse.ok("Submission graded", Map.of("id", sub.getId(), "marksObtained", sub.getMarksObtained()));
    }

    // ---- STUDY MATERIALS ----
    @GetMapping("/materials")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listMaterials(@RequestParam(required = false) Long subjectId) {
        List<StudyMaterial> list = subjectId != null
                ? studyMaterialRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId)
                : studyMaterialRepository.findByInstitutionIdOrderByCreatedAtDesc(SecurityUtils.currentInstitutionId());
        return ApiResponse.ok(list.stream().map(sm -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", sm.getId());
            m.put("title", sm.getTitle());
            m.put("description", sm.getDescription() == null ? "" : sm.getDescription());
            m.put("subjectCode", sm.getSubject().getCode());
            m.put("subjectName", sm.getSubject().getName());
            m.put("materialType", sm.getMaterialType());
            m.put("fileUrl", sm.getFileUrl() == null ? "" : sm.getFileUrl());
            m.put("fileName", sm.getFileName() == null ? "" : sm.getFileName());
            m.put("fileSizeBytes", sm.getFileSizeBytes() == null ? 0 : sm.getFileSizeBytes());
            m.put("uploadedBy", sm.getUploadedBy().getFullName());
            m.put("downloadCount", sm.getDownloadCount());
            m.put("createdAt", sm.getCreatedAt());
            return m;
        }).toList());
    }

    @PostMapping("/materials")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD','TEACHER')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadMaterial(
            @RequestParam Long subjectId,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "PDF") String materialType,
            @RequestParam(required = false) MultipartFile file
    ) {
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(() -> AppException.notFound("Subject not found"));
        User uploader = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        StudyMaterial sm = new StudyMaterial();
        sm.setInstitution(subject.getInstitution());
        sm.setSubject(subject);
        sm.setSemester(subject.getSemester());
        sm.setUploadedBy(uploader);
        sm.setTitle(title.trim());
        sm.setDescription(description);
        sm.setMaterialType(materialType.toUpperCase());
        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile stored = storageService.store(file, "materials");
            sm.setFileUrl("/api/v1/files/" + stored.storagePath());
            sm.setFileName(stored.originalName());
            sm.setFileSizeBytes(stored.sizeBytes());
        }
        StudyMaterial saved = studyMaterialRepository.save(sm);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Study material uploaded", Map.of("id", saved.getId(), "title", saved.getTitle())));
    }
}
