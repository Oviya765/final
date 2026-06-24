package com.HospitalManagement.repository;

import com.HospitalManagement.entity.Notification;
import com.HospitalManagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByUserOrderByCreatedAtDesc(User user);
    List<Notification> findAllByUserAndStatusOrderByCreatedAtDesc(User user, String status);
    long countByUserAndStatus(User user, String status);
}
