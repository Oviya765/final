package com.HospitalManagement.repository;

import com.HospitalManagement.entity.ServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceItemRepository extends JpaRepository<ServiceItem, Long> {
    Optional<ServiceItem> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<ServiceItem> findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(String name, String code);
}