package com.vehicle.inventory.dealership.service;

import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.dealership.dto.DealershipResponse;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.mapper.DealershipMapper;
import com.vehicle.inventory.dealership.repository.DealershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DealershipService {

    private final DealershipRepository dealershipRepository;

    @Transactional(readOnly = true)
    public List<DealershipResponse> findAll() {
        return dealershipRepository.findAll().stream().map(DealershipMapper::toResponse).toList();
    }

    /** Every dealership-scoped endpoint starts here, so an unknown dealership is always a 404 (EC-07). */
    @Transactional(readOnly = true)
    public Dealership getById(Long dealershipId) {
        return dealershipRepository.findById(dealershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Dealership " + dealershipId + " not found"));
    }
}