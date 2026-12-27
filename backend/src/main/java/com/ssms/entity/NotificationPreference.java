package com.ssms.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;
    @Column(name = "attendance_alerts", nullable = false)
    private boolean attendanceAlerts = true;
    @Column(name = "exam_alerts", nullable = false)
    private boolean examAlerts = true;
    @Column(name = "result_alerts", nullable = false)
    private boolean resultAlerts = true;
    @Column(name = "assignment_alerts", nullable = false)
    private boolean assignmentAlerts = true;
    @Column(name = "fee_alerts", nullable = false)
    private boolean feeAlerts = true;
    @Column(nullable = false)
    private boolean announcements = true;
    @Column(name = "email_digest", nullable = false)
    private boolean emailDigest = false;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public boolean isAttendanceAlerts() { return attendanceAlerts; }
    public void setAttendanceAlerts(boolean v) { this.attendanceAlerts = v; }
    public boolean isExamAlerts() { return examAlerts; }
    public void setExamAlerts(boolean v) { this.examAlerts = v; }
    public boolean isResultAlerts() { return resultAlerts; }
    public void setResultAlerts(boolean v) { this.resultAlerts = v; }
    public boolean isAssignmentAlerts() { return assignmentAlerts; }
    public void setAssignmentAlerts(boolean v) { this.assignmentAlerts = v; }
    public boolean isFeeAlerts() { return feeAlerts; }
    public void setFeeAlerts(boolean v) { this.feeAlerts = v; }
    public boolean isAnnouncements() { return announcements; }
    public void setAnnouncements(boolean v) { this.announcements = v; }
    public boolean isEmailDigest() { return emailDigest; }
    public void setEmailDigest(boolean v) { this.emailDigest = v; }
}
