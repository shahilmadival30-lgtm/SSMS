package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.SecurityUtils;
import com.ssms.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/academics")
@Tag(name = "Academics", description = "Academic years, departments, courses, semesters, subjects, sections, classrooms, grading rules")
public class AcademicController {
    private final InstitutionRepository institutionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final SectionRepository sectionRepository;
    private final ClassroomRepository classroomRepository;
    private final GradingRuleRepository gradingRuleRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AuditService auditService;

    public AcademicController(InstitutionRepository institutionRepository, AcademicYearRepository academicYearRepository,
                              DepartmentRepository departmentRepository, CourseRepository courseRepository,
                              SemesterRepository semesterRepository, SubjectRepository subjectRepository,
                              SectionRepository sectionRepository, ClassroomRepository classroomRepository,
                              GradingRuleRepository gradingRuleRepository, UserRepository userRepository,
                              StudentRepository studentRepository, FacultyRepository facultyRepository,
                              AuditService auditService) {
        this.institutionRepository = institutionRepository;
        this.academicYearRepository = academicYearRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.sectionRepository = sectionRepository;
        this.classroomRepository = classroomRepository;
        this.gradingRuleRepository = gradingRuleRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.auditService = auditService;
    }

    private Long resolveInstId(Long requested) {
        Long scoped = SecurityUtils.requireInstitutionId(requested);
        if (scoped != null) return scoped;
        return institutionRepository.findByDeletedFalseOrderByNameAsc().stream()
                .findFirst().map(Institution::getId)
                .orElseThrow(() -> AppException.badRequest("No institution exists yet"));
    }

    private Institution requireInst(Long requested) {
        return institutionRepository.findById(resolveInstId(requested))
                .orElseThrow(() -> AppException.notFound("Institution not found"));
    }

    // ---- RECORDS ----
    public record AcademicYearReq(@NotBlank String name, @NotNull LocalDate startDate, @NotNull LocalDate endDate, boolean current, Long institutionId) {}
    public record DepartmentReq(@NotBlank String code, @NotBlank String name, String description, String building, String email, Long hodUserId, Long institutionId) {}
    public record CourseReq(@NotBlank String code, @NotBlank String name, @NotNull Long departmentId, String degreeType, Integer durationYears, Integer totalSemesters, String description, Long institutionId) {}
    public record SubjectReq(@NotBlank String code, @NotBlank String name, @NotNull Long departmentId, @NotNull Long courseId, @NotNull Long semesterId, BigDecimal credits, String subjectType, Integer maxInternalMarks, Integer maxExternalMarks, String description) {}
    public record SectionReq(@NotBlank String name, @NotNull Long courseId, @NotNull Long semesterId, Integer capacity, Long classAdvisorId) {}
    public record ClassroomReq(@NotBlank String roomNumber, String building, String floor, Integer capacity, String roomType, Long institutionId) {}
    public record GradingRuleReq(@NotBlank String gradeLetter, @NotNull BigDecimal minPercentage, @NotNull BigDecimal maxPercentage, @NotNull BigDecimal gradePoint, String description, boolean passing) {}

    // ---- ACADEMIC YEARS ----
    @GetMapping("/academic-years")
    public ApiResponse<List<Map<String, Object>>> listYears(@RequestParam(required = false) Long institutionId) {
        Long instId = resolveInstId(institutionId);
        return ApiResponse.ok(academicYearRepository.findByInstitutionIdOrderByStartDateDesc(instId).stream().map(y -> Map.<String, Object>of(
                "id", y.getId(), "name", y.getName(), "startDate", y.getStartDate(), "endDate", y.getEndDate(),
                "current", y.isCurrent(), "status", y.getStatus()
        )).toList());
    }

    @PostMapping("/academic-years")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createYear(@Valid @RequestBody AcademicYearReq req) {
        Institution inst = requireInst(req.institutionId());
        if (req.current()) {
            academicYearRepository.findByInstitutionIdOrderByStartDateDesc(inst.getId())
                    .forEach(y -> { y.setCurrent(false); academicYearRepository.save(y); });
        }
        AcademicYear y = new AcademicYear();
        y.setInstitution(inst);
        y.setName(req.name().trim());
        y.setStartDate(req.startDate());
        y.setEndDate(req.endDate());
        y.setCurrent(req.current());
        AcademicYear saved = academicYearRepository.save(y);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Academic year created", Map.of("id", saved.getId(), "name", saved.getName())));
    }

    // ---- DEPARTMENTS ----
    @GetMapping("/departments")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listDepartments(@RequestParam(required = false) Long institutionId) {
        Long instId = resolveInstId(institutionId);
        return ApiResponse.ok(departmentRepository.findByInstitutionIdAndDeletedFalseOrderByNameAsc(instId).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", d.getCode());
            m.put("name", d.getName());
            m.put("description", d.getDescription());
            m.put("building", d.getBuilding());
            m.put("email", d.getEmail());
            m.put("status", d.getStatus());
            m.put("hodUserId", d.getHodUser() != null ? d.getHodUser().getId() : null);
            m.put("hodName", d.getHodUser() != null ? d.getHodUser().getFullName() : "Unassigned");
            m.put("studentCount", studentRepository.countByDepartmentIdAndDeletedFalse(d.getId()));
            m.put("facultyCount", facultyRepository.countByDepartmentIdAndDeletedFalse(d.getId()));
            return m;
        }).toList());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createDepartment(@Valid @RequestBody DepartmentReq req) {
        Institution inst = requireInst(req.institutionId());
        Department d = new Department();
        d.setInstitution(inst);
        d.setCode(req.code().trim().toUpperCase());
        d.setName(req.name().trim());
        d.setDescription(req.description());
        d.setBuilding(req.building());
        d.setEmail(req.email());
        if (req.hodUserId() != null) {
            userRepository.findById(req.hodUserId()).ifPresent(d::setHodUser);
        }
        Department saved = departmentRepository.save(d);
        auditService.log(inst.getId(), "CREATE", "DEPARTMENT", String.valueOf(saved.getId()), "Created department " + saved.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Department created", Map.of("id", saved.getId(), "code", saved.getCode(), "name", saved.getName())));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentReq req) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> AppException.notFound("Department not found"));
        SecurityUtils.requireInstitutionId(d.getInstitution().getId());
        d.setCode(req.code().trim().toUpperCase());
        d.setName(req.name().trim());
        d.setDescription(req.description());
        d.setBuilding(req.building());
        d.setEmail(req.email());
        d.setHodUser(req.hodUserId() != null ? userRepository.findById(req.hodUserId()).orElse(null) : null);
        departmentRepository.save(d);
        auditService.log(d.getInstitution().getId(), "UPDATE", "DEPARTMENT", String.valueOf(d.getId()), "Updated department " + d.getName());
        return ApiResponse.ok("Department updated", Map.of("id", d.getId(), "name", d.getName()));
    }

    @DeleteMapping("/departments/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ApiResponse<Void> deleteDepartment(@PathVariable Long id) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> AppException.notFound("Department not found"));
        SecurityUtils.requireInstitutionId(d.getInstitution().getId());
        d.setDeleted(true);
        departmentRepository.save(d);
        return ApiResponse.message("Department archived");
    }

    // ---- COURSES & SEMESTERS ----
    @GetMapping("/courses")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listCourses(@RequestParam(required = false) Long institutionId) {
        Long instId = resolveInstId(institutionId);
        return ApiResponse.ok(courseRepository.findByInstitutionIdAndDeletedFalseOrderByNameAsc(instId).stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("code", c.getCode());
            m.put("name", c.getName());
            m.put("departmentId", c.getDepartment().getId());
            m.put("departmentName", c.getDepartment().getName());
            m.put("degreeType", c.getDegreeType());
            m.put("durationYears", c.getDurationYears());
            m.put("totalSemesters", c.getTotalSemesters());
            m.put("description", c.getDescription());
            m.put("status", c.getStatus());
            m.put("semesters", semesterRepository.findByCourseIdOrderBySemesterNumberAsc(c.getId()).stream()
                    .map(s -> Map.<String, Object>of("id", s.getId(), "number", s.getSemesterNumber(), "name", s.getName())).toList());
            return m;
        }).toList());
    }

    @PostMapping("/courses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createCourse(@Valid @RequestBody CourseReq req) {
        Institution inst = requireInst(req.institutionId());
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> AppException.notFound("Department not found"));
        Course c = new Course();
        c.setInstitution(inst);
        c.setDepartment(dept);
        c.setCode(req.code().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setDegreeType(req.degreeType() == null ? "UNDERGRADUATE" : req.degreeType());
        c.setDurationYears(req.durationYears() == null ? 4 : req.durationYears());
        int totalSems = req.totalSemesters() == null ? c.getDurationYears() * 2 : req.totalSemesters();
        c.setTotalSemesters(totalSems);
        c.setDescription(req.description());
        Course saved = courseRepository.save(c);

        AcademicYear currentYear = academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(inst.getId()).orElse(null);
        for (int i = 1; i <= totalSems; i++) {
            Semester s = new Semester();
            s.setCourse(saved);
            s.setSemesterNumber(i);
            s.setName("Semester " + i);
            s.setAcademicYear(currentYear);
            semesterRepository.save(s);
        }
        auditService.log(inst.getId(), "CREATE", "COURSE", String.valueOf(saved.getId()), "Created course " + saved.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Course created with " + totalSems + " semesters", Map.of("id", saved.getId(), "name", saved.getName())));
    }

    @GetMapping("/courses/{courseId}/semesters")
    public ApiResponse<List<Map<String, Object>>> listSemesters(@PathVariable Long courseId) {
        return ApiResponse.ok(semesterRepository.findByCourseIdOrderBySemesterNumberAsc(courseId).stream()
                .map(s -> Map.<String, Object>of("id", s.getId(), "semesterNumber", s.getSemesterNumber(), "name", s.getName(), "active", s.isActive()))
                .toList());
    }

    // ---- SUBJECTS ----
    @GetMapping("/subjects")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listSubjects(@RequestParam(required = false) Long courseId,
                                                               @RequestParam(required = false) Long semesterId,
                                                               @RequestParam(required = false) Long institutionId) {
        List<Subject> list;
        if (courseId != null && semesterId != null) {
            list = subjectRepository.findByCourseIdAndSemesterIdAndDeletedFalseOrderByCodeAsc(courseId, semesterId);
        } else {
            list = subjectRepository.findByInstitutionIdAndDeletedFalseOrderByCodeAsc(resolveInstId(institutionId));
        }
        return ApiResponse.ok(list.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("code", s.getCode());
            m.put("name", s.getName());
            m.put("departmentId", s.getDepartment().getId());
            m.put("departmentName", s.getDepartment().getName());
            m.put("courseId", s.getCourse().getId());
            m.put("courseName", s.getCourse().getName());
            m.put("semesterId", s.getSemester().getId());
            m.put("semesterName", s.getSemester().getName());
            m.put("credits", s.getCredits());
            m.put("subjectType", s.getSubjectType());
            m.put("maxInternalMarks", s.getMaxInternalMarks());
            m.put("maxExternalMarks", s.getMaxExternalMarks());
            m.put("status", s.getStatus());
            return m;
        }).toList());
    }

    @PostMapping("/subjects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createSubject(@Valid @RequestBody SubjectReq req) {
        Course course = courseRepository.findById(req.courseId()).orElseThrow(() -> AppException.notFound("Course not found"));
        SecurityUtils.requireInstitutionId(course.getInstitution().getId());
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> AppException.notFound("Department not found"));
        Semester sem = semesterRepository.findById(req.semesterId()).orElseThrow(() -> AppException.notFound("Semester not found"));

        Subject s = new Subject();
        s.setInstitution(course.getInstitution());
        s.setDepartment(dept);
        s.setCourse(course);
        s.setSemester(sem);
        s.setCode(req.code().trim().toUpperCase());
        s.setName(req.name().trim());
        s.setCredits(req.credits() == null ? BigDecimal.valueOf(3.0) : req.credits());
        s.setSubjectType(req.subjectType() == null ? "THEORY" : req.subjectType().toUpperCase());
        s.setMaxInternalMarks(req.maxInternalMarks() == null ? 40 : req.maxInternalMarks());
        s.setMaxExternalMarks(req.maxExternalMarks() == null ? 60 : req.maxExternalMarks());
        s.setDescription(req.description());
        Subject saved = subjectRepository.save(s);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Subject created", Map.of("id", saved.getId(), "code", saved.getCode(), "name", saved.getName())));
    }

    // ---- SECTIONS ----
    @GetMapping("/sections")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listSections(@RequestParam(required = false) Long courseId,
                                                               @RequestParam(required = false) Long semesterId,
                                                               @RequestParam(required = false) Long institutionId) {
        List<Section> list = (courseId != null && semesterId != null)
                ? sectionRepository.findByCourseIdAndSemesterIdOrderByNameAsc(courseId, semesterId)
                : sectionRepository.findByInstitutionIdOrderByNameAsc(resolveInstId(institutionId));
        return ApiResponse.ok(list.stream().map(sec -> Map.<String, Object>of(
                "id", sec.getId(), "name", sec.getName(), "capacity", sec.getCapacity(),
                "courseId", sec.getCourse().getId(), "courseName", sec.getCourse().getName(),
                "semesterId", sec.getSemester().getId(), "semesterName", sec.getSemester().getName(),
                "advisorName", sec.getClassAdvisor() != null ? sec.getClassAdvisor().getFullName() : "Unassigned"
        )).toList());
    }

    @PostMapping("/sections")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createSection(@Valid @RequestBody SectionReq req) {
        Course course = courseRepository.findById(req.courseId()).orElseThrow(() -> AppException.notFound("Course not found"));
        Semester sem = semesterRepository.findById(req.semesterId()).orElseThrow(() -> AppException.notFound("Semester not found"));
        Section sec = new Section();
        sec.setInstitution(course.getInstitution());
        sec.setCourse(course);
        sec.setSemester(sem);
        sec.setName(req.name().trim());
        sec.setCapacity(req.capacity() == null ? 60 : req.capacity());
        if (req.classAdvisorId() != null) userRepository.findById(req.classAdvisorId()).ifPresent(sec::setClassAdvisor);
        Section saved = sectionRepository.save(sec);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Section created", Map.of("id", saved.getId(), "name", saved.getName())));
    }

    // ---- CLASSROOMS ----
    @GetMapping("/classrooms")
    public ApiResponse<List<Map<String, Object>>> listClassrooms(@RequestParam(required = false) Long institutionId) {
        Long instId = resolveInstId(institutionId);
        return ApiResponse.ok(classroomRepository.findByInstitutionIdOrderByRoomNumberAsc(instId).stream()
                .map(r -> Map.<String, Object>of(
                        "id", r.getId(), "roomNumber", r.getRoomNumber(),
                        "building", r.getBuilding() == null ? "" : r.getBuilding(),
                        "floor", r.getFloor() == null ? "" : r.getFloor(),
                        "capacity", r.getCapacity(), "roomType", r.getRoomType(), "status", r.getStatus()
                )).toList());
    }

    @PostMapping("/classrooms")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createClassroom(@Valid @RequestBody ClassroomReq req) {
        Institution inst = requireInst(req.institutionId());
        Classroom c = new Classroom();
        c.setInstitution(inst);
        c.setRoomNumber(req.roomNumber().trim());
        c.setBuilding(req.building());
        c.setFloor(req.floor());
        c.setCapacity(req.capacity() == null ? 60 : req.capacity());
        c.setRoomType(req.roomType() == null ? "LECTURE_HALL" : req.roomType());
        Classroom saved = classroomRepository.save(c);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Classroom created", Map.of("id", saved.getId(), "roomNumber", saved.getRoomNumber())));
    }

    // ---- GRADING RULES ----
    @GetMapping("/grading-rules")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listGradingRules(@RequestParam(required = false) Long institutionId) {
        return ApiResponse.ok(gradingRuleRepository.findByInstitutionIdOrderByMinPercentageDesc(resolveInstId(institutionId)).stream()
                .map(g -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", g.getId());
                    m.put("gradeLetter", g.getGradeLetter());
                    m.put("minPercentage", g.getMinPercentage());
                    m.put("maxPercentage", g.getMaxPercentage());
                    m.put("gradePoint", g.getGradePoint());
                    m.put("description", g.getDescription());
                    m.put("passing", g.isPassing());
                    return m;
                }).toList());
    }

    @PostMapping("/grading-rules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Transactional
    public ResponseEntity<ApiResponse<GradingRule>> createGradingRule(@Valid @RequestBody GradingRuleReq req) {
        Institution inst = requireInst(null);
        GradingRule g = new GradingRule();
        g.setInstitution(inst);
        g.setGradeLetter(req.gradeLetter().trim().toUpperCase());
        g.setMinPercentage(req.minPercentage());
        g.setMaxPercentage(req.maxPercentage());
        g.setGradePoint(req.gradePoint());
        g.setDescription(req.description());
        g.setPassing(req.passing());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Grading rule saved", gradingRuleRepository.save(g)));
    }
}
