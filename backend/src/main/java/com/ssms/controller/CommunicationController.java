package com.ssms.controller;

import com.ssms.common.ApiResponse;
import com.ssms.common.AppException;
import com.ssms.entity.*;
import com.ssms.repository.*;
import com.ssms.security.SecurityUtils;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/communication")
@Tag(name = "Communication", description = "Announcements, notifications, preferences, direct messages, and academic calendar")
public class CommunicationController {
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final MessageRepository messageRepository;
    private final AcademicCalendarRepository calendarRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final InstitutionRepository institutionRepository;
    private final NotificationService notificationService;

    public CommunicationController(AnnouncementRepository announcementRepository,
                                   NotificationRepository notificationRepository,
                                   NotificationPreferenceRepository preferenceRepository,
                                   MessageRepository messageRepository,
                                   AcademicCalendarRepository calendarRepository,
                                   UserRepository userRepository, DepartmentRepository departmentRepository,
                                   InstitutionRepository institutionRepository, NotificationService notificationService) {
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.messageRepository = messageRepository;
        this.calendarRepository = calendarRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.institutionRepository = institutionRepository;
        this.notificationService = notificationService;
    }

    public record AnnouncementReq(@NotBlank String title, @NotBlank String content, String audience, String priority, boolean pinned, Long departmentId) {}
    public record MessageReq(@NotNull Long recipientId, String subject, @NotBlank String body) {}
    public record CalendarReq(@NotBlank String title, String description, String eventType, @NotNull LocalDate startDate, @NotNull LocalDate endDate, Long departmentId) {}
    public record PrefReq(boolean attendanceAlerts, boolean examAlerts, boolean resultAlerts, boolean assignmentAlerts, boolean feeAlerts, boolean announcements, boolean emailDigest) {}

    // ---- ANNOUNCEMENTS ----
    @GetMapping("/announcements")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listAnnouncements() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<Announcement> list = instId != null
                ? announcementRepository.findByInstitutionIdOrderByPinnedDescCreatedAtDesc(instId)
                : announcementRepository.findAll();
        return ApiResponse.ok(list.stream().map(a -> Map.<String, Object>of(
                "id", a.getId(), "title", a.getTitle(), "content", a.getContent(),
                "audience", a.getAudience(), "priority", a.getPriority(), "pinned", a.isPinned(),
                "authorName", a.getAuthor().getFullName(),
                "departmentName", a.getDepartment() != null ? a.getDepartment().getName() : "All Departments",
                "createdAt", a.getCreatedAt()
        )).toList());
    }

    @PostMapping("/announcements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD','TEACHER')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createAnnouncement(@Valid @RequestBody AnnouncementReq req) {
        User author = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        Institution inst = author.getInstitution() != null ? author.getInstitution()
                : institutionRepository.findByDeletedFalseOrderByNameAsc().stream().findFirst().orElseThrow();
        Announcement a = new Announcement();
        a.setInstitution(inst);
        a.setAuthor(author);
        if (req.departmentId() != null) departmentRepository.findById(req.departmentId()).ifPresent(a::setDepartment);
        a.setTitle(req.title().trim());
        a.setContent(req.content().trim());
        a.setAudience(req.audience() == null ? "ALL" : req.audience().toUpperCase());
        a.setPriority(req.priority() == null ? "NORMAL" : req.priority().toUpperCase());
        a.setPinned(req.pinned());
        Announcement saved = announcementRepository.save(a);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Announcement published", Map.of("id", saved.getId(), "title", saved.getTitle())));
    }

    // ---- NOTIFICATIONS ----
    @GetMapping("/notifications")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> notifications() {
        Long uid = SecurityUtils.currentUserId();
        List<Notification> list = notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(uid);
        long unread = notificationRepository.countByUserIdAndReadFalse(uid);
        return ApiResponse.ok(Map.of(
                "unreadCount", unread,
                "items", list.stream().map(n -> Map.<String, Object>of(
                        "id", n.getId(), "title", n.getTitle(), "message", n.getMessage(),
                        "category", n.getCategory(), "read", n.isRead(),
                        "actionUrl", n.getActionUrl() == null ? "" : n.getActionUrl(),
                        "createdAt", n.getCreatedAt()
                )).toList()
        ));
    }

    @PatchMapping("/notifications/{id}/read")
    @Transactional
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        Notification n = notificationRepository.findById(id).orElseThrow(() -> AppException.notFound("Notification not found"));
        if (!n.getUser().getId().equals(SecurityUtils.currentUserId())) throw AppException.forbidden("Access denied");
        n.setRead(true);
        n.setReadAt(Instant.now());
        notificationRepository.save(n);
        return ApiResponse.message("Marked as read");
    }

    @PostMapping("/notifications/read-all")
    @Transactional
    public ApiResponse<Void> markAllRead() {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(SecurityUtils.currentUserId());
        Instant now = Instant.now();
        unread.forEach(n -> { n.setRead(true); n.setReadAt(now); });
        notificationRepository.saveAll(unread);
        return ApiResponse.message("All notifications marked as read");
    }

    @GetMapping("/notifications/preferences")
    @Transactional
    public ApiResponse<Map<String, Object>> getPreferences() {
        Long uid = SecurityUtils.currentUserId();
        NotificationPreference pref = preferenceRepository.findByUserId(uid).orElseGet(() -> {
            NotificationPreference p = new NotificationPreference();
            p.setUser(userRepository.findById(uid).orElseThrow());
            return preferenceRepository.save(p);
        });
        return ApiResponse.ok(toPrefMap(pref));
    }

    @PutMapping("/notifications/preferences")
    @Transactional
    public ApiResponse<Map<String, Object>> updatePreferences(@RequestBody PrefReq req) {
        Long uid = SecurityUtils.currentUserId();
        NotificationPreference p = preferenceRepository.findByUserId(uid).orElseGet(() -> {
            NotificationPreference np = new NotificationPreference();
            np.setUser(userRepository.findById(uid).orElseThrow());
            return np;
        });
        p.setAttendanceAlerts(req.attendanceAlerts());
        p.setExamAlerts(req.examAlerts());
        p.setResultAlerts(req.resultAlerts());
        p.setAssignmentAlerts(req.assignmentAlerts());
        p.setFeeAlerts(req.feeAlerts());
        p.setAnnouncements(req.announcements());
        p.setEmailDigest(req.emailDigest());
        return ApiResponse.ok("Preferences saved", toPrefMap(preferenceRepository.save(p)));
    }

    private Map<String, Object> toPrefMap(NotificationPreference p) {
        return Map.of(
                "attendanceAlerts", p.isAttendanceAlerts(),
                "examAlerts", p.isExamAlerts(),
                "resultAlerts", p.isResultAlerts(),
                "assignmentAlerts", p.isAssignmentAlerts(),
                "feeAlerts", p.isFeeAlerts(),
                "announcements", p.isAnnouncements(),
                "emailDigest", p.isEmailDigest()
        );
    }

    // ---- MESSAGES ----
    @GetMapping("/messages")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> messages() {
        Long uid = SecurityUtils.currentUserId();
        return ApiResponse.ok(Map.of(
                "inbox", messageRepository.findByRecipientIdOrderByCreatedAtDesc(uid).stream().map(this::toMsgMap).toList(),
                "sent", messageRepository.findBySenderIdOrderByCreatedAtDesc(uid).stream().map(this::toMsgMap).toList(),
                "unreadCount", messageRepository.countByRecipientIdAndReadFalse(uid)
        ));
    }

    @PostMapping("/messages")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendMessage(@Valid @RequestBody MessageReq req) {
        User sender = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        User recipient = userRepository.findById(req.recipientId()).orElseThrow(() -> AppException.notFound("Recipient not found"));
        if (!SecurityUtils.isSuperAdmin() && sender.getInstitution() != null && recipient.getInstitution() != null
                && !sender.getInstitution().getId().equals(recipient.getInstitution().getId())) {
            throw AppException.forbidden("Cannot message users outside your institution");
        }
        Message m = new Message();
        m.setInstitution(sender.getInstitution() != null ? sender.getInstitution() : recipient.getInstitution());
        m.setSender(sender);
        m.setRecipient(recipient);
        m.setSubject(req.subject());
        m.setBody(req.body().trim());
        Message saved = messageRepository.save(m);
        notificationService.notify(recipient, "New message from " + sender.getFullName(),
                req.subject() != null ? req.subject() : req.body().substring(0, Math.min(80, req.body().length())),
                "MESSAGE", "/app/communication");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Message sent", toMsgMap(saved)));
    }

    @GetMapping("/recipients")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> recipients() {
        Long instId = SecurityUtils.currentInstitutionId();
        Long myId = SecurityUtils.currentUserId();
        List<User> users = instId != null ? userRepository.findByInstitutionIdAndDeletedFalse(instId) : userRepository.findAll();
        return ApiResponse.ok(users.stream().filter(u -> !u.getId().equals(myId)).limit(50)
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(), "fullName", u.getFullName(), "email", u.getEmail(),
                        "role", u.getRoles().stream().map(Role::getName).findFirst().orElse("USER")
                )).toList());
    }

    // ---- ACADEMIC CALENDAR ----
    @GetMapping("/calendar")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> calendar() {
        Long instId = SecurityUtils.currentInstitutionId();
        List<AcademicCalendar> list = instId != null ? calendarRepository.findByInstitutionIdOrderByStartDateAsc(instId) : calendarRepository.findAll();
        return ApiResponse.ok(list.stream().map(c -> Map.<String, Object>of(
                "id", c.getId(), "title", c.getTitle(), "description", c.getDescription() == null ? "" : c.getDescription(),
                "eventType", c.getEventType(), "startDate", c.getStartDate(), "endDate", c.getEndDate(),
                "departmentName", c.getDepartment() != null ? c.getDepartment().getName() : "All"
        )).toList());
    }

    @PostMapping("/calendar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PRINCIPAL','HOD')")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createEvent(@Valid @RequestBody CalendarReq req) {
        User creator = userRepository.findById(SecurityUtils.currentUserId()).orElseThrow();
        Institution inst = creator.getInstitution() != null ? creator.getInstitution()
                : institutionRepository.findByDeletedFalseOrderByNameAsc().stream().findFirst().orElseThrow();
        AcademicCalendar ev = new AcademicCalendar();
        ev.setInstitution(inst);
        ev.setTitle(req.title().trim());
        ev.setDescription(req.description());
        ev.setEventType(req.eventType() == null ? "EVENT" : req.eventType().toUpperCase());
        ev.setStartDate(req.startDate());
        ev.setEndDate(req.endDate());
        ev.setCreatedBy(creator);
        if (req.departmentId() != null) departmentRepository.findById(req.departmentId()).ifPresent(ev::setDepartment);
        AcademicCalendar saved = calendarRepository.save(ev);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Calendar event added", Map.of("id", saved.getId(), "title", saved.getTitle())));
    }

    private Map<String, Object> toMsgMap(Message m) {
        return Map.of(
                "id", m.getId(), "senderId", m.getSender().getId(), "senderName", m.getSender().getFullName(),
                "recipientId", m.getRecipient().getId(), "recipientName", m.getRecipient().getFullName(),
                "subject", m.getSubject() == null ? "(No subject)" : m.getSubject(),
                "body", m.getBody(), "read", m.isRead(), "createdAt", m.getCreatedAt()
        );
    }
}
