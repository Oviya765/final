package com.HospitalManagement.service;

import com.HospitalManagement.entity.Notification;
import com.HospitalManagement.entity.Patient;
import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.repository.NotificationRepository;
import com.HospitalManagement.repository.UserRepository;
import com.HospitalManagement.responsedto.NotificationResponseDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationResponseDto createNotification(User target, Patient patient, String message, String category, String severity) {
        if (target == null) {
            return null;
        }
        logger.info("Creating notification for user: {}, category: {}, severity: {}", target.getEmail(), category, severity);
        Notification notification = Notification.builder()
                .user(target)
                .patient(patient)
                .message(message)
                .category(category)
                .severity(severity)
                .status("UNREAD")
                .channel("PUSH")
                .build();
        Notification saved = notificationRepository.save(notification);
        return toDto(saved);
    }

    public void createNotificationForRole(Roles role, Patient patient, String message, String category, String severity) {
        logger.info("Creating notification for all users with role: {}, category: {}", role, category);
        List<User> users = userRepository.findAllByRole(role);
        for (User user : users) {
            createNotification(user, patient, message, category, severity);
        }
    }

    public void notifyPatient(Patient patient, String message, String category, String severity) {
        if (patient == null) return;
        try {
            // Parse email from contactInfoJson
            String email = null;
            String json = patient.getContactInfoJson();
            if (json != null && json.contains("\"email\":\"")) {
                int start = json.indexOf("\"email\":\"") + 9;
                int end = json.indexOf("\"", start);
                if (start > 9 && end > start) {
                    email = json.substring(start, end);
                }
            }
            if (email != null && !email.isBlank()) {
                userRepository.findByEmail(email.trim()).ifPresent(user -> {
                    createNotification(user, patient, message, category, severity);
                });
            }
        } catch (Exception e) {
            logger.error("Failed to notify patient", e);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getUserNotifications(User user) {
        logger.debug("Fetching notifications for user: {}", user.getEmail());
        return notificationRepository.findAllByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        logger.debug("Fetching unread count for user: {}", user.getEmail());
        return notificationRepository.countByUserAndStatus(user, "UNREAD");
    }

    public NotificationResponseDto markAsRead(Long id, User user) {
        logger.info("Marking notification as read: {}", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!notification.getUser().getUserId().equals(user.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        notification.setStatus("READ");
        notification.setReadAt(LocalDateTime.now());
        return toDto(notificationRepository.save(notification));
    }

    public void markAllAsRead(User user) {
        logger.info("Marking all notifications as read for user: {}", user.getEmail());
        List<Notification> unread = notificationRepository.findAllByUserAndStatusOrderByCreatedAtDesc(user, "UNREAD");
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setStatus("READ");
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }

    private NotificationResponseDto toDto(Notification n) {
        return new NotificationResponseDto(
                n.getNotificationId(),
                n.getUser().getUserId(),
                n.getPatient() != null ? n.getPatient().getPatientId() : null,
                n.getPatient() != null ? n.getPatient().getName() : null,
                n.getMessage(),
                n.getCategory(),
                n.getChannel(),
                n.getSeverity(),
                n.getStatus(),
                n.getCreatedAt(),
                n.getReadAt()
        );
    }
}
