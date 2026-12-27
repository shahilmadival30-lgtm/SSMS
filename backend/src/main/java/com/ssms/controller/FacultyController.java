package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.common.PageResponse;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/faculty")
@Tag(name = "Faculty", description = "Faculty registration, subject assignments, workload, and attendance")
public class FacultyController {
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAttendanceRepository facultyAttendanceRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final SectionRepository sectionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public FacultyController(FacultyRepository facultyRepository, FacultySubjectRepository facultySubjectRepository,
                             FacultyAttendanceRepository facultyAttendanceRepository, UserRepository userRepository,
                             RoleRepository roleRepository, DepartmentRepository departmentRepository,
                             SubjectRepository subjectRepository, SectionRepository sectionRepository,
                             AcademicYearRepository academicYearRepository, PasswordEncoder passwordEncoder,
                             AuditService auditService) {
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.facultyAttendanceRepository = facultyAttendanceRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.subjectRepository = subjectRepository;
        this.sectionRepository = sectionRepository;
        this.academicYearRepository = academicYearRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public record CreateFacultyReq(
            @NotBlank String firstName, @NotBlank String lastName,
            @NotBlank @Email String email, String phone, String password,
            @NotNull Long departmentId, String designation, String qualification,
            String specialization, Integer experienceYears, LocalDate dateOfJoining,
            String employmentType, String role
    ) {}

    public record AssignSubjectReq(@NotNull Long subjectId, Long sectionId) {}
    public record FacultyAttReq(@NotNull Long facultyId, @NotNull LocalDate date, @NotBlank String status, String remarks) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER','STUDENT')")
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<Map<String, Object>>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long instId = SecurityUtils.currentInstitutionId();
        String search = (q == null) ? "" : q.trim();
        Page<Faculty> res = facultyRepository.search(instId, departmentId, search,
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.ASC, "facultyCode")));
        return ApiResponse.ok(PageResponse.from(res.map(this::toMap)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('TEACHER','HOD')")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> me() {
        Faculty f = facultyRepository.findByUserIdAndDeletedFalse(SecurityUtils.currentUserId())
                .orElseThrow(() -> AppException.notFound("Faculty profile not found"));
        return ApiResponse.ok(toMap(f));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CreateFacultyReq req) {
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> AppException.notFound("Department not found"));
        SecurityUtils.requireInstitutionId(dept.getInstitution().getId());
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw AppException.conflict("A user with this email already exists");
        }
        String roleName = (req.role() != null && req.role().equalsIgnoreCase("HOD")) ? "HOD" : "TEACHER";
        Role role = roleRepository.findByName(roleName).orElseThrow(() -> AppException.badRequest("Role missing"));
        String code = dept.getInstitution().getCode() + "-FAC-" + String.format("%04d", facultyRepository.count() + 1);

        User u = new User();
        u.setInstitution(dept.getInstitution());
        u.setFirstName(req.firstName().trim());
        u.setLastName(req.lastName().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setUsername(code.toLowerCase().replaceAll("[^a-z0-9]", ""));
        u.setPhone(req.phone());
        u.setPasswordHash(passwordEncoder.encode(req.password() != null && req.password().length() >= 8 ? req.password() : "Faculty@123"));
        u.setStatus("ACTIVE");
        u.setRoles(new HashSet<>(Set.of(role)));
        User savedUser = userRepository.save(u);

        Faculty f = new Faculty();
        f.setInstitution(dept.getInstitution());
        f.setUser(savedUser);
        f.setDepartment(dept);
        f.setFacultyCode(code);
        f.setDesignation(req.designation() == null ? "Assistant Professor" : req.designation());
        f.setQualification(req.qualification());
        f.setSpecialization(req.specialization());
        f.setExperienceYears(req.experienceYears() == null ? 0 : req.experienceYears());
        f.setDateOfJoining(req.dateOfJoining() == null ? LocalDate.now() : req.dateOfJoining());
        f.setEmploymentType(req.employmentType() == null ? "FULL_TIME" : req.employmentType());
        Faculty saved = facultyRepository.save(f);

        auditService.log(dept.getInstitution().getId(), "CREATE", "FACULTY", String.valueOf(saved.getId()), "Registered faculty " + saved.getFacultyCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Faculty registered", toMap(saved)));
    }

    @PostMapping("/{id}/assign-subject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ApiResponse<Map<String, Object>> assignSubject(@PathVariable Long id, @Valid @RequestBody AssignSubjectReq req) {
        Faculty f = facultyRepository.findById(id).orElseThrow(() -> AppException.notFound("Faculty not found"));
        Subject s = subjectRepository.findById(req.subjectId()).orElseThrow(() -> AppException.notFound("Subject not found"));
        Section sec = req.sectionId() != null ? sectionRepository.findById(req.sectionId()).orElse(null) : null;
        if (facultySubjectRepository.existsByFacultyIdAndSubjectIdAndSectionId(f.getId(), s.getId(), req.sectionId())) {
            throw AppException.conflict("This subject is already assigned to this faculty member");
        }
        FacultySubject fs = new FacultySubject();
        fs.setFaculty(f);
        fs.setSubject(s);
        fs.setSection(sec);
        fs.setAcademicYear(academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(f.getInstitution().getId()).orElse(null));
        facultySubjectRepository.save(fs);
        return ApiResponse.ok("Subject assigned to faculty", Map.of("facultyId", f.getId(), "subjectId", s.getId()));
    }

    @PostMapping("/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD')")
    @Transactional
    public ApiResponse<Map<String, Object>> markAttendance(@Valid @RequestBody FacultyAttReq req) {
        Faculty f = facultyRepository.findById(req.facultyId()).orElseThrow(() -> AppException.notFound("Faculty not found"));
        FacultyAttendance fa = facultyAttendanceRepository.findByFacultyIdAndAttendanceDate(f.getId(), req.date())
                .orElseGet(FacultyAttendance::new);
        fa.setInstitution(f.getInstitution());
        fa.setFaculty(f);
        fa.setAttendanceDate(req.date());
        fa.setStatus(req.status().trim().toUpperCase());
        fa.setRemarks(req.remarks());
        userRepository.findById(SecurityUtils.currentUserId()).ifPresent(fa::setMarkedBy);
        facultyAttendanceRepository.save(fa);
        return ApiResponse.ok("Faculty attendance saved", Map.of("facultyId", f.getId(), "date", req.date(), "status", fa.getStatus()));
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> getAttendanceByDate(@RequestParam LocalDate date) {
        Long instId = SecurityUtils.currentInstitutionId();
        return ApiResponse.ok(facultyAttendanceRepository.findByInstitutionIdAndAttendanceDateOrderByFacultyIdAsc(instId, date)
                .stream().map(fa -> Map.<String, Object>of(
                        "id", fa.getId(), "facultyId", fa.getFaculty().getId(),
                        "facultyName", fa.getFaculty().getUser().getFullName(),
                        "facultyCode", fa.getFaculty().getFacultyCode(),
                        "date", fa.getAttendanceDate(), "status", fa.getStatus(),
                        "remarks", fa.getRemarks() == null ? "" : fa.getRemarks()
                )).toList());
    }

    private Map<String, Object> toMap(Faculty f) {
        List<Map<String, Object>> subjects = facultySubjectRepository.findByFacultyId(f.getId()).stream()
                .map(fs -> Map.<String, Object>of(
                        "id", fs.getSubject().getId(), "code", fs.getSubject().getCode(),
                        "name", fs.getSubject().getName(), "credits", fs.getSubject().getCredits(),
                        "sectionName", fs.getSection() != null ? fs.getSection().getName() : "All"
                )).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("userId", f.getUser().getId());
        m.put("facultyCode", f.getFacultyCode());
        m.put("firstName", f.getUser().getFirstName());
        m.put("lastName", f.getUser().getLastName());
        m.put("fullName", f.getUser().getFullName());
        m.put("email", f.getUser().getEmail());
        m.put("phone", f.getUser().getPhone());
        m.put("departmentId", f.getDepartment().getId());
        m.put("departmentName", f.getDepartment().getName());
        m.put("designation", f.getDesignation());
        m.put("qualification", f.getQualification());
        m.put("specialization", f.getSpecialization());
        m.put("experienceYears", f.getExperienceYears());
        m.put("dateOfJoining", f.getDateOfJoining());
        m.put("dateOfBirth", f.getDateOfBirth());
        m.put("gender", f.getGender());
        m.put("bloodGroup", f.getBloodGroup());
        m.put("address", f.getAddress());
        m.put("city", f.getCity());
        m.put("state", f.getState());
        m.put("emergencyContact", f.getEmergencyContact());
        m.put("employmentType", f.getEmploymentType());
        m.put("status", f.getStatus());
        m.put("assignedSubjects", subjects);
        m.put("workloadCount", subjects.size());
        return m;
    }
}
