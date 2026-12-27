package com.ssms.service;

import com.ssms.entity.Notification;
import com.ssms.entity.NotificationPreference;
import com.ssms.entity.User;
import com.ssms.repository.NotificationPreferenceRepository;
import com.ssms.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceRepository preferenceRepository) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
    }

    public void notify(User user, String title, String message, String category, String actionUrl) {
        if (user == null) return;
        NotificationPreference pref = preferenceRepository.findByUserId(user.getId()).orElse(null);
        if (pref != null) {
            boolean allowed = switch (category) {
                case "ATTENDANCE" -> pref.isAttendanceAlerts();
                case "EXAM" -> pref.isExamAlerts();
                case "RESULT" -> pref.isResultAlerts();
                case "ASSIGNMENT" -> pref.isAssignmentAlerts();
                case "FEE" -> pref.isFeeAlerts();
                case "ANNOUNCEMENT" -> pref.isAnnouncements();
                default -> true;
            };
            if (!allowed) return;
        }
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setCategory(category);
        n.setActionUrl(actionUrl);
        notificationRepository.save(n);
    }
}
