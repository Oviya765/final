package com.HospitalManagement.service;

import com.HospitalManagement.entity.ServiceItem;
import com.HospitalManagement.repository.ServiceItemRepository;
import com.HospitalManagement.responsedto.ServiceItemResponseDto;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceItemService {

    private static final Logger logger = LoggerFactory.getLogger(ServiceItemService.class);

    private final ServiceItemRepository serviceItemRepository;

    public List<ServiceItemResponseDto> getAllServiceItems() {
        logger.debug("Fetching all service items");
        List<ServiceItemResponseDto> response = new ArrayList<>();
        for (ServiceItem serviceItem : serviceItemRepository.findAll()) {
            response.add(toResponse(serviceItem));
        }
        logger.info("Retrieved {} service items", response.size());
        return response;
    }

    private ServiceItemResponseDto toResponse(ServiceItem serviceItem) {
        return new ServiceItemResponseDto(
                serviceItem.getServiceItemId(),
                serviceItem.getCode(),
                serviceItem.getName(),
                serviceItem.getPrice(),
                serviceItem.getDepartment(),
                serviceItem.getBillingCategory(),
                serviceItem.getStatus()
        );
    }
}
