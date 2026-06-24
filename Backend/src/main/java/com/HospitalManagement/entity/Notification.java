package com.HospitalManagement.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 50)
    private String category; // e.g. "APPOINTMENT", "PRESCRIPTION", "LAB_RESULT", "BILLING"

    @Column(nullable = false, length = 30)
    private String channel; // "PUSH", "EMAIL", "SMS"

    @Column(nullable = false, length = 30)
    private String severity; // "INFO", "WARNING", "CRITICAL"

    @Column(nullable = false, length = 30)
    private String status; // "UNREAD", "READ"

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime readAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = "UNREAD";
        }
        if (channel == null) {
            channel = "PUSH";
        }
        if (severity == null) {
            severity = "INFO";
        }
    }
}
