package com.HospitalManagement.controller;

import com.HospitalManagement.responsedto.ServiceItemResponseDto;
import com.HospitalManagement.service.ServiceItemService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/finance/service-items")
@RequiredArgsConstructor
public class ServiceItemController {

    private final ServiceItemService serviceItemService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('FINANCE_OFFICER', 'ADMIN', 'RECEPTION')")
    public List<ServiceItemResponseDto> getAllServiceItems() {
        return serviceItemService.getAllServiceItems();
    }
}
