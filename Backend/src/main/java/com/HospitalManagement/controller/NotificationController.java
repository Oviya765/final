package com.HospitalManagement.controller;

import com.HospitalManagement.entity.User;
import com.HospitalManagement.responsedto.NotificationResponseDto;
import com.HospitalManagement.service.AuthService;
import com.HospitalManagement.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<NotificationResponseDto>> getUserNotifications() {
        User currentUser = authService.getAuthenticatedUser();
        List<NotificationResponseDto> list = notificationService.getUserNotifications(currentUser);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount() {
        User currentUser = authService.getAuthenticatedUser();
        long count = notificationService.getUnreadCount(currentUser);
        return ResponseEntity.ok(count);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponseDto> markAsRead(@PathVariable Long id) {
        User currentUser = authService.getAuthenticatedUser();
        NotificationResponseDto dto = notificationService.markAsRead(id, currentUser);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() {
        User currentUser = authService.getAuthenticatedUser();
        notificationService.markAllAsRead(currentUser);
        return ResponseEntity.noContent().build();
    }
}
