package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.common.PageResponse;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.CustomUserDetails;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import com.ssms.service.FileStorageService;
import com.ssms.service.ReportExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.Year;
import java.util.*;

@RestController
@RequestMapping("/api/v1/students")
@Tag(name = "Students", description = "Student admission, lifecycle, documents, parent linking, and Excel import/export")
public class StudentController {
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final InstitutionRepository institutionRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final ParentRepository parentRepository;
    private final StudentParentRepository studentParentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final FileStorageService storageService;
    private final ReportExportService exportService;

    public StudentController(StudentRepository studentRepository, UserRepository userRepository,
                             RoleRepository roleRepository, InstitutionRepository institutionRepository,
                             DepartmentRepository departmentRepository, CourseRepository courseRepository,
                             SemesterRepository semesterRepository, SectionRepository sectionRepository,
                             AcademicYearRepository academicYearRepository, ParentRepository parentRepository,
                             StudentParentRepository studentParentRepository, EnrollmentRepository enrollmentRepository,
                             PasswordEncoder passwordEncoder, AuditService auditService,
                             FileStorageService storageService, ReportExportService exportService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.institutionRepository = institutionRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.academicYearRepository = academicYearRepository;
        this.parentRepository = parentRepository;
        this.studentParentRepository = studentParentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.storageService = storageService;
        this.exportService = exportService;
    }

    public record CreateStudentReq(
            @NotBlank String firstName, @NotBlank String lastName,
            @NotBlank @Email String email, String phone, String password,
            @NotNull Long departmentId, @NotNull Long courseId,
            Long semesterId, Long sectionId, String rollNumber,
            LocalDate dateOfBirth, String gender, String bloodGroup,
            String guardianName, String guardianPhone, String guardianEmail, String guardianRelation,
            String address, String city, String state, String postalCode,
            String previousEducation, String category, Long institutionId
    ) {}

    public record UpdateStudentReq(
            String firstName, String lastName, String phone,
            Long departmentId, Long courseId, Long semesterId, Long sectionId,
            String rollNumber, LocalDate dateOfBirth, String gender, String bloodGroup,
            String guardianName, String guardianPhone, String guardianEmail, String guardianRelation,
            String address, String city, String state, String postalCode, String status
    ) {}

    public record LinkParentReq(@NotNull Long parentUserId, String relationship, boolean primary) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER','PARENT')")
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("PARENT")) {
            List<Map<String, Object>> children = parentRepository.findByUserId(u.getId())
                    .map(p -> studentParentRepository.findByParentId(p.getId()).stream()
                            .map(sp -> toStudentMap(sp.getStudent())).toList())
                    .orElse(List.of());
            return ApiResponse.ok(new PageResponse<>(children, 0, children.size(), children.size(), 1, true));
        }
        Long instId = SecurityUtils.currentInstitutionId();
        String search = (q == null) ? "" : q.trim();
        String st = (status == null) ? "" : status.trim().toUpperCase();
        Page<Student> res = studentRepository.search(instId, departmentId, courseId, semesterId, st, search,
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return ApiResponse.ok(PageResponse.from(res.map(this::toStudentMap)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> myProfile() {
        Student s = studentRepository.findByUserIdAndDeletedFalse(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("Student profile not found"));
        return ApiResponse.ok(toStudentMap(s));
    }

    @GetMapping("/my-children")
    @PreAuthorize("hasRole('PARENT')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> myChildren() {
        Parent p = parentRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("Parent profile not found"));
        return ApiResponse.ok(studentParentRepository.findByParentId(p.getId()).stream()
                .map(sp -> {
                    Map<String, Object> m = toStudentMap(sp.getStudent());
                    m.put("relationship", sp.getRelationship());
                    return m;
                }).toList());
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> getById(@PathVariable Long id) {
        Student s = studentRepository.findById(id).filter(st -> !st.isDeleted())
                .orElseThrow(() -> AppException.notFound("Student not found"));
        assertCanViewStudent(s);
        return ApiResponse.ok(toStudentMap(s));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> admit(@Valid @RequestBody CreateStudentReq req) {
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> AppException.notFound("Department not found"));
        Course course = courseRepository.findById(req.courseId()).orElseThrow(() -> AppException.notFound("Course not found"));
        Long instId = SecurityUtils.requireInstitutionId(dept.getInstitution().getId());
        Institution inst = institutionRepository.findById(instId != null ? instId : dept.getInstitution().getId())
                .orElseThrow(() -> AppException.notFound("Institution not found"));

        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw AppException.conflict("A user with this email already exists");
        }

        String seq = String.format("%04d", studentRepository.count() + 1);
        String year = String.valueOf(Year.now().getValue());
        String code = inst.getCode() + "-STU-" + year + "-" + seq;
        String admNo = "ADM" + year + String.format("%05d", studentRepository.count() + 1);
        while (studentRepository.findByStudentCode(code).isPresent()) {
            code = inst.getCode() + "-STU-" + year + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        }
        while (studentRepository.findByAdmissionNumber(admNo).isPresent()) {
            admNo = "ADM" + year + (int) (Math.random() * 90000 + 10000);
        }

        Role studentRole = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> AppException.badRequest("STUDENT role missing"));
        User u = new User();
        u.setInstitution(inst);
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setEmail(req.email().trim().toLowerCase());
        String baseUsername = code.toLowerCase().replaceAll("[^a-z0-9]", "");
        u.setUsername(userRepository.existsByUsernameIgnoreCase(baseUsername) ? baseUsername + (System.currentTimeMillis() % 1000) : baseUsername);
        u.setPhone(req.phone());
        u.setPasswordHash(passwordEncoder.encode(req.password() != null && req.password().length() >= 8 ? req.password() : "Student@123"));
        u.setStatus("ACTIVE");
        u.setRoles(new HashSet<>(Set.of(studentRole)));
        User savedUser = userRepository.save(u);

        Semester sem = req.semesterId() != null ? semesterRepository.findById(req.semesterId()).orElse(null)
                : semesterRepository.findByCourseIdOrderBySemesterNumberAsc(course.getId()).stream().findFirst().orElse(null);
        Section sec = req.sectionId() != null ? sectionRepository.findById(req.sectionId()).orElse(null) : null;
        AcademicYear ay = academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(null);

        Student s = new Student();
        s.setInstitution(inst);
        s.setUser(savedUser);
        s.setDepartment(dept);
        s.setCourse(course);
        s.setSemester(sem);
        s.setSection(sec);
        s.setAcademicYear(ay);
        s.setStudentCode(code);
        s.setAdmissionNumber(admNo);
        s.setRollNumber(req.rollNumber());
        s.setAdmissionDate(LocalDate.now());
        s.setDateOfBirth(req.dateOfBirth());
        s.setGender(req.gender());
        s.setBloodGroup(req.bloodGroup());
        s.setGuardianName(req.guardianName());
        s.setGuardianPhone(req.guardianPhone());
        s.setGuardianEmail(req.guardianEmail());
        s.setGuardianRelation(req.guardianRelation());
        s.setAddress(req.address());
        s.setCity(req.city());
        s.setState(req.state());
        s.setPostalCode(req.postalCode());
        s.setPreviousEducation(req.previousEducation());
        s.setCategory(req.category());
        s.setStatus("ACTIVE");
        Student saved = studentRepository.save(s);

        if (sem != null && ay != null) {
            Enrollment en = new Enrollment();
            en.setStudent(saved);
            en.setCourse(course);
            en.setSemester(sem);
            en.setSection(sec);
            en.setAcademicYear(ay);
            en.setStatus("ENROLLED");
            enrollmentRepository.save(en);
        }

        auditService.log(inst.getId(), "ADMIT", "STUDENT", String.valueOf(saved.getId()),
                "Admitted student " + saved.getStudentCode() + " (" + savedUser.getFullName() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student admitted successfully", toStudentMap(saved)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody UpdateStudentReq req) {
        Student s = studentRepository.findById(id).filter(st -> !st.isDeleted())
                .orElseThrow(() -> AppException.notFound("Student not found"));
        SecurityUtils.requireInstitutionId(s.getInstitution().getId());
        User u = s.getUser();
        if (req.firstName() != null && !req.firstName().isBlank()) u.setFirstName(req.firstName().trim());
        if (req.lastName() != null && !req.lastName().isBlank()) u.setLastName(req.lastName().trim());
        if (req.phone() != null) u.setPhone(req.phone());
        userRepository.save(u);

        if (req.departmentId() != null) departmentRepository.findById(req.departmentId()).ifPresent(s::setDepartment);
        if (req.courseId() != null) courseRepository.findById(req.courseId()).ifPresent(s::setCourse);
        if (req.semesterId() != null) semesterRepository.findById(req.semesterId()).ifPresent(s::setSemester);
        if (req.sectionId() != null) sectionRepository.findById(req.sectionId()).ifPresent(s::setSection);
        if (req.rollNumber() != null) s.setRollNumber(req.rollNumber());
        if (req.dateOfBirth() != null) s.setDateOfBirth(req.dateOfBirth());
        if (req.gender() != null) s.setGender(req.gender());
        if (req.bloodGroup() != null) s.setBloodGroup(req.bloodGroup());
        if (req.guardianName() != null) s.setGuardianName(req.guardianName());
        if (req.guardianPhone() != null) s.setGuardianPhone(req.guardianPhone());
        if (req.guardianEmail() != null) s.setGuardianEmail(req.guardianEmail());
        if (req.guardianRelation() != null) s.setGuardianRelation(req.guardianRelation());
        if (req.address() != null) s.setAddress(req.address());
        if (req.city() != null) s.setCity(req.city());
        if (req.state() != null) s.setState(req.state());
        if (req.postalCode() != null) s.setPostalCode(req.postalCode());
        if (req.status() != null && Set.of("ACTIVE","GRADUATED","SUSPENDED","DROPPED","ALUMNI","ARCHIVED").contains(req.status().toUpperCase())) {
            s.setStatus(req.status().toUpperCase());
        }
        studentRepository.save(s);
        auditService.log(s.getInstitution().getId(), "UPDATE", "STUDENT", String.valueOf(s.getId()), "Updated student " + s.getStudentCode());
        return ApiResponse.ok("Student updated", toStudentMap(s));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Void> archive(@PathVariable Long id) {
        Student s = studentRepository.findById(id).orElseThrow(() -> AppException.notFound("Student not found"));
        SecurityUtils.requireInstitutionId(s.getInstitution().getId());
        s.setStatus("ARCHIVED");
        s.setDeleted(true);
        studentRepository.save(s);
        auditService.log(s.getInstitution().getId(), "ARCHIVE", "STUDENT", String.valueOf(s.getId()), "Archived student " + s.getStudentCode());
        return ApiResponse.message("Student archived");
    }

    @PostMapping("/{id}/photo")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','STUDENT')")
    @Transactional
    public ApiResponse<Map<String, String>> uploadPhoto(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        Student s = studentRepository.findById(id).orElseThrow(() -> AppException.notFound("Student not found"));
        assertCanViewStudent(s);
        FileStorageService.StoredFile stored = storageService.store(file, "student-photos");
        s.setPhotoUrl("/api/v1/files/" + stored.storagePath());
        studentRepository.save(s);
        return ApiResponse.ok("Photo uploaded", Map.of("photoUrl", s.getPhotoUrl()));
    }

    @PostMapping("/{id}/link-parent")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> linkParent(@PathVariable Long id, @Valid @RequestBody LinkParentReq req) {
        Student s = studentRepository.findById(id).orElseThrow(() -> AppException.notFound("Student not found"));
        User parentUser = userRepository.findById(req.parentUserId()).orElseThrow(() -> AppException.notFound("Parent user not found"));
        Parent parent = parentRepository.findByUserId(parentUser.getId()).orElseGet(() -> {
            Parent p = new Parent();
            p.setInstitution(s.getInstitution());
            p.setUser(parentUser);
            return parentRepository.save(p);
        });
        StudentParent sp = new StudentParent();
        sp.setStudent(s);
        sp.setParent(parent);
        sp.setRelationship(req.relationship() == null ? "GUARDIAN" : req.relationship().toUpperCase());
        sp.setPrimary(req.primary());
        studentParentRepository.save(sp);
        return ApiResponse.ok("Parent linked to student", Map.of("studentId", s.getId(), "parentId", parent.getId()));
    }

    @GetMapping("/export/excel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportExcel() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<Student> list = instId == null ? studentRepository.findAll().stream().filter(s -> !s.isDeleted()).toList()
                : studentRepository.findByInstitutionIdAndDeletedFalseOrderByStudentCodeAsc(instId);
        List<String> headers = List.of("Student ID", "Admission No", "Full Name", "Email", "Phone", "Department", "Course", "Semester", "Status");
        List<List<String>> rows = list.stream().map(s -> List.of(
                s.getStudentCode(), s.getAdmissionNumber(), s.getUser().getFullName(), s.getUser().getEmail(),
                s.getUser().getPhone() == null ? "" : s.getUser().getPhone(),
                s.getDepartment().getName(), s.getCourse().getName(),
                s.getSemester() != null ? s.getSemester().getName() : "-", s.getStatus()
        )).toList();
        byte[] bytes = exportService.buildExcel("Students", headers, rows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=students.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @PostMapping("/import/excel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file,
                                                        @RequestParam Long departmentId,
                                                        @RequestParam Long courseId) {
        int imported = 0;
        List<String> errors = new ArrayList<>();
        try (Workbook wb = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String fn = fmt.formatCellValue(row.getCell(0)).trim();
                String ln = fmt.formatCellValue(row.getCell(1)).trim();
                String em = fmt.formatCellValue(row.getCell(2)).trim();
                String ph = fmt.formatCellValue(row.getCell(3)).trim();
                if (fn.isBlank() || em.isBlank()) continue;
                try {
                    admit(new CreateStudentReq(fn, ln.isBlank() ? "-" : ln, em, ph, "Student@123",
                            departmentId, courseId, null, null, null, null, null, null,
                            null, null, null, null, null, null, null, null, null, null, null));
                    imported++;
                } catch (Exception ex) {
                    errors.add("Row " + (i + 1) + ": " + ex.getMessage());
                }
            }
        } catch (Exception e) {
            throw AppException.badRequest("Could not parse Excel file. Ensure .xlsx format with columns: FirstName, LastName, Email, Phone.");
        }
        return ApiResponse.ok("Bulk import completed", Map.of("imported", imported, "errors", errors));
    }

    private void assertCanViewStudent(Student s) {
        CustomUserDetails u = SecurityUtils.currentUser();
        if (u.hasRole("SUPER_ADMIN")) return;
        if (u.hasRole("STUDENT") && !s.getUser().getId().equals(u.getId())) {
            throw AppException.forbidden("Students may only access their own record");
        }
        if (u.hasRole("PARENT") && !studentParentRepository.existsByParentUserIdAndStudentId(u.getId(), s.getId())) {
            throw AppException.forbidden("Parents may only access linked children");
        }
        if (u.getInstitutionId() != null && !u.getInstitutionId().equals(s.getInstitution().getId())) {
            throw AppException.forbidden("Access denied across institutions");
        }
    }

    private Map<String, Object> toStudentMap(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("userId", s.getUser().getId());
        m.put("studentCode", s.getStudentCode());
        m.put("admissionNumber", s.getAdmissionNumber());
        m.put("rollNumber", s.getRollNumber());
        m.put("firstName", s.getUser().getFirstName());
        m.put("lastName", s.getUser().getLastName());
        m.put("fullName", s.getUser().getFullName());
        m.put("email", s.getUser().getEmail());
        m.put("phone", s.getUser().getPhone());
        m.put("photoUrl", s.getPhotoUrl());
        m.put("institutionId", s.getInstitution().getId());
        m.put("departmentId", s.getDepartment().getId());
        m.put("departmentName", s.getDepartment().getName());
        m.put("courseId", s.getCourse().getId());
        m.put("courseName", s.getCourse().getName());
        m.put("semesterId", s.getSemester() != null ? s.getSemester().getId() : null);
        m.put("semesterName", s.getSemester() != null ? s.getSemester().getName() : null);
        m.put("sectionId", s.getSection() != null ? s.getSection().getId() : null);
        m.put("sectionName", s.getSection() != null ? s.getSection().getName() : null);
        m.put("admissionDate", s.getAdmissionDate());
        m.put("dateOfBirth", s.getDateOfBirth());
        m.put("gender", s.getGender());
        m.put("bloodGroup", s.getBloodGroup());
        m.put("nationality", s.getNationality());
        m.put("category", s.getCategory());
        m.put("guardianName", s.getGuardianName());
        m.put("guardianPhone", s.getGuardianPhone());
        m.put("guardianEmail", s.getGuardianEmail());
        m.put("guardianRelation", s.getGuardianRelation());
        m.put("address", s.getAddress());
        m.put("city", s.getCity());
        m.put("state", s.getState());
        m.put("postalCode", s.getPostalCode());
        m.put("previousEducation", s.getPreviousEducation());
        m.put("status", s.getStatus());
        m.put("createdAt", s.getCreatedAt());
        return m;
    }
}
