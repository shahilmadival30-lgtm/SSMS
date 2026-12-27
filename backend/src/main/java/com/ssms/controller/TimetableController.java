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

import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/timetables")
@Tag(name = "Timetable", description = "Weekly scheduling with teacher, classroom, and section conflict detection")
public class TimetableController {
    private final TimetableRepository timetableRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final ClassroomRepository classroomRepository;
    private final AcademicYearRepository academicYearRepository;
    private final AuditService auditService;

    public TimetableController(TimetableRepository timetableRepository, CourseRepository courseRepository,
                               SemesterRepository semesterRepository, SectionRepository sectionRepository,
                               SubjectRepository subjectRepository, FacultyRepository facultyRepository,
                               ClassroomRepository classroomRepository, AcademicYearRepository academicYearRepository,
                               AuditService auditService) {
        this.timetableRepository = timetableRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.classroomRepository = classroomRepository;
        this.academicYearRepository = academicYearRepository;
        this.auditService = auditService;
    }

    public record TimetableReq(
            @NotNull Long courseId, @NotNull Long semesterId, @NotNull Long sectionId,
            @NotNull Long subjectId, @NotNull Long facultyId, @NotNull Long classroomId,
            @NotBlank String dayOfWeek, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
            boolean published
    ) {}

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) Long sectionId,
                                                       @RequestParam(required = false) Long facultyId) {
        List<Timetable> list;
        if (sectionId != null) {
            list = timetableRepository.findBySectionIdOrderByDayOfWeekAscStartTimeAsc(sectionId);
        } else if (facultyId != null) {
            list = timetableRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(facultyId);
        } else {
            Long instId = SecurityUtils.currentInstitutionId();
            list = instId != null ? timetableRepository.findByInstitutionIdOrderByDayOfWeekAscStartTimeAsc(instId)
                    : timetableRepository.findAll();
        }
        return ApiResponse.ok(list.stream().map(this::toMap).toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody TimetableReq req) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw AppException.badRequest("End time must be after start time");
        }
        String day = req.dayOfWeek().trim().toUpperCase();
        if (!Set.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY").contains(day)) {
            throw AppException.badRequest("Invalid day of week: " + day);
        }
        Course course = courseRepository.findById(req.courseId()).orElseThrow(() -> AppException.notFound("Course not found"));
        SecurityUtils.requireInstitutionId(course.getInstitution().getId());
        Semester sem = semesterRepository.findById(req.semesterId()).orElseThrow(() -> AppException.notFound("Semester not found"));
        Section sec = sectionRepository.findById(req.sectionId()).orElseThrow(() -> AppException.notFound("Section not found"));
        Subject sub = subjectRepository.findById(req.subjectId()).orElseThrow(() -> AppException.notFound("Subject not found"));
        Faculty fac = facultyRepository.findById(req.facultyId()).orElseThrow(() -> AppException.notFound("Faculty not found"));
        Classroom room = classroomRepository.findById(req.classroomId()).orElseThrow(() -> AppException.notFound("Classroom not found"));

        List<Timetable> conflicts = timetableRepository.findConflicts(
                course.getInstitution().getId(), day, req.startTime(), req.endTime(),
                fac.getId(), room.getId(), sec.getId(), null);
        if (!conflicts.isEmpty()) {
            Timetable c = conflicts.get(0);
            String reason = c.getFaculty().getId().equals(fac.getId()) ? "Teacher " + fac.getUser().getFullName() + " is already scheduled"
                    : c.getClassroom().getId().equals(room.getId()) ? "Classroom " + room.getRoomNumber() + " is already booked"
                    : "Section " + sec.getName() + " already has a class";
            throw AppException.conflict("Timetable conflict on " + day + " (" + c.getStartTime() + "-" + c.getEndTime() + "): " + reason);
        }

        Timetable t = new Timetable();
        t.setInstitution(course.getInstitution());
        t.setAcademicYear(academicYearRepository.findFirstByInstitutionIdAndCurrentTrue(course.getInstitution().getId()).orElse(null));
        t.setCourse(course);
        t.setSemester(sem);
        t.setSection(sec);
        t.setSubject(sub);
        t.setFaculty(fac);
        t.setClassroom(room);
        t.setDayOfWeek(day);
        t.setStartTime(req.startTime());
        t.setEndTime(req.endTime());
        t.setPublished(req.published());
        Timetable saved = timetableRepository.save(t);
        auditService.log(course.getInstitution().getId(), "CREATE", "TIMETABLE", String.valueOf(saved.getId()),
                "Scheduled " + sub.getCode() + " on " + day + " " + req.startTime() + "-" + req.endTime());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Timetable slot added", toMap(saved)));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ApiResponse<Map<String, Object>> togglePublish(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean published) {
        Timetable t = timetableRepository.findById(id).orElseThrow(() -> AppException.notFound("Timetable slot not found"));
        t.setPublished(published);
        timetableRepository.save(t);
        return ApiResponse.ok(published ? "Slot published" : "Slot unpublished", toMap(t));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','HOD')")
    @Transactional
    public ApiResponse<Void> delete(@PathVariable Long id) {
        Timetable t = timetableRepository.findById(id).orElseThrow(() -> AppException.notFound("Slot not found"));
        SecurityUtils.requireInstitutionId(t.getInstitution().getId());
        timetableRepository.delete(t);
        return ApiResponse.message("Timetable slot removed");
    }

    private Map<String, Object> toMap(Timetable t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("courseId", t.getCourse().getId());
        m.put("courseName", t.getCourse().getName());
        m.put("semesterId", t.getSemester().getId());
        m.put("semesterName", t.getSemester().getName());
        m.put("sectionId", t.getSection().getId());
        m.put("sectionName", t.getSection().getName());
        m.put("subjectId", t.getSubject().getId());
        m.put("subjectCode", t.getSubject().getCode());
        m.put("subjectName", t.getSubject().getName());
        m.put("facultyId", t.getFaculty().getId());
        m.put("facultyName", t.getFaculty().getUser().getFullName());
        m.put("classroomId", t.getClassroom().getId());
        m.put("roomNumber", t.getClassroom().getRoomNumber());
        m.put("dayOfWeek", t.getDayOfWeek());
        m.put("startTime", t.getStartTime().toString());
        m.put("endTime", t.getEndTime().toString());
        m.put("published", t.isPublished());
        return m;
    }
}
