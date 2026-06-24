package com.HospitalManagement.service;

import com.HospitalManagement.entity.Notification;
import com.HospitalManagement.entity.Patient;
import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.repository.NotificationRepository;
import com.HospitalManagement.repository.UserRepository;
import com.HospitalManagement.responsedto.NotificationResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Notification Service Tests")
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User user;
    private Patient patient;
    private Notification notification;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        now = LocalDateTime.now();

        user = User.builder()
                .userId(1L)
                .name("Test User")
                .email("testuser@hospital.com")
                .role(Roles.CLINICIAN)
                .build();

        patient = Patient.builder()
                .patientId(10L)
                .name("John Doe")
                .contactInfoJson("{\"email\":\"john.doe@example.com\"}")
                .build();

        notification = Notification.builder()
                .notificationId(100L)
                .user(user)
                .patient(patient)
                .message("Test Message")
                .category("APPOINTMENT")
                .severity("INFO")
                .status("UNREAD")
                .channel("PUSH")
                .createdAt(now)
                .build();
    }

    @Test
    @DisplayName("1. Should create notification successfully")
    void testCreateNotification_Success() {
        // Arrange
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        NotificationResponseDto result = notificationService.createNotification(user, patient, "Test Message", "APPOINTMENT", "INFO");

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.notificationId());
        assertEquals(1L, result.userId());
        assertEquals(10L, result.patientId());
        assertEquals("John Doe", result.patientName());
        assertEquals("Test Message", result.message());
        assertEquals("APPOINTMENT", result.category());
        assertEquals("INFO", result.severity());
        assertEquals("UNREAD", result.status());
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    @DisplayName("2. Should create notification for all users with specified role")
    void testCreateNotificationForRole_Success() {
        // Arrange
        User anotherUser = User.builder().userId(2L).name("Clinician 2").email("clinician2@hospital.com").role(Roles.CLINICIAN).build();
        List<User> clinicians = Arrays.asList(user, anotherUser);
        when(userRepository.findAllByRole(Roles.CLINICIAN)).thenReturn(clinicians);

        Notification notification2 = Notification.builder()
                .notificationId(101L)
                .user(anotherUser)
                .patient(patient)
                .message("Role message")
                .category("PRESCRIPTION")
                .severity("WARNING")
                .status("UNREAD")
                .channel("PUSH")
                .createdAt(now)
                .build();

        when(notificationRepository.save(any(Notification.class)))
                .thenReturn(notification)
                .thenReturn(notification2);

        // Act
        notificationService.createNotificationForRole(Roles.CLINICIAN, patient, "Role message", "PRESCRIPTION", "WARNING");

        // Assert
        verify(userRepository, times(1)).findAllByRole(Roles.CLINICIAN);
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    @DisplayName("3. Should notify patient successfully by parsing email")
    void testNotifyPatient_Success() {
        // Arrange
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        // Act
        notificationService.notifyPatient(patient, "Test Message", "APPOINTMENT", "INFO");

        // Assert
        verify(userRepository, times(1)).findByEmail("john.doe@example.com");
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    @DisplayName("4. Should retrieve notifications for user successfully")
    void testGetUserNotifications_Success() {
        // Arrange
        when(notificationRepository.findAllByUserOrderByCreatedAtDesc(user)).thenReturn(Arrays.asList(notification));

        // Act
        List<NotificationResponseDto> result = notificationService.getUserNotifications(user);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).notificationId());
        verify(notificationRepository, times(1)).findAllByUserOrderByCreatedAtDesc(user);
    }

    @Test
    @DisplayName("5. Should get unread count successfully")
    void testGetUnreadCount_Success() {
        // Arrange
        when(notificationRepository.countByUserAndStatus(user, "UNREAD")).thenReturn(5L);

        // Act
        long count = notificationService.getUnreadCount(user);

        // Assert
        assertEquals(5L, count);
        verify(notificationRepository, times(1)).countByUserAndStatus(user, "UNREAD");
    }

    @Test
    @DisplayName("6. Should mark notification as read successfully")
    void testMarkAsRead_Success() {
        // Arrange
        when(notificationRepository.findById(100L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
            Notification savedNotif = invocation.getArgument(0);
            return savedNotif;
        });

        // Act
        NotificationResponseDto result = notificationService.markAsRead(100L, user);

        // Assert
        assertNotNull(result);
        assertEquals("READ", result.status());
        assertNotNull(result.readAt());
        verify(notificationRepository, times(1)).findById(100L);
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    @DisplayName("7. Should throw NOT_FOUND exception when marking non-existent notification as read")
    void testMarkAsRead_NotFound() {
        // Arrange
        when(notificationRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            notificationService.markAsRead(999L, user);
        });
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Notification not found", exception.getReason());
        verify(notificationRepository, times(1)).findById(999L);
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    @DisplayName("8. Should throw FORBIDDEN exception when marking other user's notification as read")
    void testMarkAsRead_Forbidden() {
        // Arrange
        User anotherUser = User.builder().userId(2L).email("other@hospital.com").build();
        when(notificationRepository.findById(100L)).thenReturn(Optional.of(notification));

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            notificationService.markAsRead(100L, anotherUser);
        });
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertEquals("Access denied", exception.getReason());
        verify(notificationRepository, times(1)).findById(100L);
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    @DisplayName("9. Should mark all unread notifications as read")
    void testMarkAllAsRead_Success() {
        // Arrange
        Notification notif2 = Notification.builder()
                .notificationId(102L)
                .user(user)
                .status("UNREAD")
                .build();
        List<Notification> unreadList = Arrays.asList(notification, notif2);
        when(notificationRepository.findAllByUserAndStatusOrderByCreatedAtDesc(user, "UNREAD")).thenReturn(unreadList);

        // Act
        notificationService.markAllAsRead(user);

        // Assert
        assertEquals("READ", notification.getStatus());
        assertEquals("READ", notif2.getStatus());
        assertNotNull(notification.getReadAt());
        assertNotNull(notif2.getReadAt());
        verify(notificationRepository, times(1)).findAllByUserAndStatusOrderByCreatedAtDesc(user, "UNREAD");
        verify(notificationRepository, times(1)).saveAll(unreadList);
    }
}
