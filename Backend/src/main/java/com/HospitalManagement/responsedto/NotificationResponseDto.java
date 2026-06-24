package com.HospitalManagement.responsedto;

import java.time.LocalDateTime;

public record NotificationResponseDto(
        Long notificationId,
        Long userId,
        Long patientId,
        String patientName,
        String message,
        String category,
        String channel,
        String severity,
        String status,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {}
