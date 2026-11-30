package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.ReleaseAllocationRequest;
import com.mpeda.app.dto.request.ReserveAllocationRequest;
import com.mpeda.app.dto.response.AllocationResponse;
import com.mpeda.app.entity.AllocationEntity;
import com.mpeda.app.entity.QuantityBalanceEntity;
import com.mpeda.app.entity.QuantityLedgerEntity;
import com.mpeda.app.entity.enums.AllocationStatus;
import com.mpeda.app.entity.enums.LedgerEntryType;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.AllocationRepository;
import com.mpeda.app.repository.QuantityBalanceRepository;
import com.mpeda.app.repository.QuantityLedgerRepository;
import com.mpeda.app.service.AllocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AllocationServiceImpl implements AllocationService {

    private final AllocationRepository allocationRepository;
    private final QuantityBalanceRepository quantityBalanceRepository;
    private final QuantityLedgerRepository quantityLedgerRepository;

    @Override
    @Transactional
    public AllocationResponse reserveAllocation(ReserveAllocationRequest request) {
        log.info("Attempting to reserve quantity: {} {} for sourceLotId: {}, buyerId: {}, idempotencyKey: {}",
                request.getQuantity(), request.getUnit(), request.getSourceLotId(), request.getBuyerId(), request.getIdempotencyKey());

        // Check idempotency
        Optional<AllocationEntity> existingOpt = allocationRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingOpt.isPresent()) {
            AllocationEntity existing = existingOpt.get();
            if (existing.getSourceLotId().equals(request.getSourceLotId())
                    && existing.getBuyerId().equals(request.getBuyerId())
                    && existing.getQuantity().compareTo(request.getQuantity()) == 0) {
                log.info("Idempotent reservation request detected for key: {}. Returning existing allocation id: {}",
                        request.getIdempotencyKey(), existing.getId());
                return mapToResponse(existing);
            } else {
                log.warn("Idempotency key {} reused with conflicting payload parameters", request.getIdempotencyKey());
                throw new ConflictException("Idempotency key " + request.getIdempotencyKey() + " already used with different parameters");
            }
        }

        // Lock and verify balance
        QuantityBalanceEntity balance = quantityBalanceRepository.findBySourceLotIdForUpdate(request.getSourceLotId())
                .orElseThrow(() -> new BadRequestException("No quantity balance record found for source lot: " + request.getSourceLotId()));

        if (balance.getAvailableQuantity().compareTo(request.getQuantity()) < 0) {
            log.warn("Insufficient available quantity for lot {}. Requested: {}, Available: {}",
                    request.getSourceLotId(), request.getQuantity(), balance.getAvailableQuantity());
            throw new BadRequestException("Insufficient available quantity for lot " + request.getSourceLotId()
                    + ". Requested: " + request.getQuantity() + ", Available: " + balance.getAvailableQuantity());
        }

        // Deduct available, add to reserved
        BigDecimal newAvailable = balance.getAvailableQuantity().subtract(request.getQuantity());
        BigDecimal newReserved = balance.getReservedQuantity().add(request.getQuantity());

        balance.setAvailableQuantity(newAvailable);
        balance.setReservedQuantity(newReserved);
        quantityBalanceRepository.save(balance);

        // Create allocation record
        AllocationEntity allocation = AllocationEntity.builder()
                .sourceLotId(request.getSourceLotId())
                .buyerId(request.getBuyerId())
                .quantity(request.getQuantity())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit().trim() : "KG")
                .status(AllocationStatus.RESERVED)
                .idempotencyKey(request.getIdempotencyKey())
                .build();

        AllocationEntity savedAllocation = allocationRepository.save(allocation);

        // Log movement in quantity ledger
        QuantityLedgerEntity ledger = QuantityLedgerEntity.builder()
                .sourceLotId(request.getSourceLotId())
                .allocation(savedAllocation)
                .entryType(LedgerEntryType.RESERVE)
                .quantity(request.getQuantity())
                .balanceAfter(newAvailable)
                .build();
        quantityLedgerRepository.save(ledger);

        log.info("Reservation completed successfully. Allocation ID: {}, New available balance: {}",
                savedAllocation.getId(), newAvailable);

        return mapToResponse(savedAllocation);
    }

    @Override
    @Transactional
    public AllocationResponse confirmAllocation(UUID id) {
        log.info("Confirming allocation id: {}", id);

        AllocationEntity allocation = allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with id: " + id));

        if (allocation.getStatus() == AllocationStatus.CONFIRMED) {
            log.info("Allocation {} already confirmed, returning current state idempotently", id);
            return mapToResponse(allocation);
        }

        if (allocation.getStatus() == AllocationStatus.RELEASED) {
            throw new ConflictException("Cannot confirm allocation with status RELEASED");
        }

        QuantityBalanceEntity balance = quantityBalanceRepository.findBySourceLotIdForUpdate(allocation.getSourceLotId())
                .orElseThrow(() -> new BadRequestException("No quantity balance record found for source lot: " + allocation.getSourceLotId()));

        balance.setReservedQuantity(balance.getReservedQuantity().subtract(allocation.getQuantity()));
        balance.setAllocatedQuantity(balance.getAllocatedQuantity().add(allocation.getQuantity()));
        quantityBalanceRepository.save(balance);

        allocation.setStatus(AllocationStatus.CONFIRMED);
        AllocationEntity updated = allocationRepository.save(allocation);

        QuantityLedgerEntity ledger = QuantityLedgerEntity.builder()
                .sourceLotId(allocation.getSourceLotId())
                .allocation(updated)
                .entryType(LedgerEntryType.CONFIRM)
                .quantity(allocation.getQuantity())
                .balanceAfter(balance.getAvailableQuantity())
                .build();
        quantityLedgerRepository.save(ledger);

        log.info("Allocation {} successfully confirmed", id);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public AllocationResponse releaseAllocation(UUID id, ReleaseAllocationRequest request) {
        log.info("Releasing allocation id: {}, reason: {}", id, request != null ? request.getReason() : "N/A");

        AllocationEntity allocation = allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with id: " + id));

        if (allocation.getStatus() == AllocationStatus.RELEASED) {
            log.info("Allocation {} already released, returning current state idempotently", id);
            return mapToResponse(allocation);
        }

        if (allocation.getStatus() == AllocationStatus.CONFIRMED) {
            throw new ConflictException("Cannot release already confirmed allocation");
        }

        QuantityBalanceEntity balance = quantityBalanceRepository.findBySourceLotIdForUpdate(allocation.getSourceLotId())
                .orElseThrow(() -> new BadRequestException("No quantity balance record found for source lot: " + allocation.getSourceLotId()));

        BigDecimal newAvailable = balance.getAvailableQuantity().add(allocation.getQuantity());
        BigDecimal newReserved = balance.getReservedQuantity().subtract(allocation.getQuantity());

        balance.setAvailableQuantity(newAvailable);
        balance.setReservedQuantity(newReserved);
        quantityBalanceRepository.save(balance);

        allocation.setStatus(AllocationStatus.RELEASED);
        AllocationEntity updated = allocationRepository.save(allocation);

        QuantityLedgerEntity ledger = QuantityLedgerEntity.builder()
                .sourceLotId(allocation.getSourceLotId())
                .allocation(updated)
                .entryType(LedgerEntryType.RELEASE)
                .quantity(allocation.getQuantity())
                .balanceAfter(newAvailable)
                .build();
        quantityLedgerRepository.save(ledger);

        log.info("Allocation {} successfully released. Restored available balance: {}", id, newAvailable);
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public AllocationResponse getAllocationById(UUID id) {
        log.debug("Fetching allocation by id: {}", id);
        AllocationEntity entity = allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with id: " + id));
        return mapToResponse(entity);
    }

    private AllocationResponse mapToResponse(AllocationEntity entity) {
        return AllocationResponse.builder()
                .id(entity.getId())
                .sourceLotId(entity.getSourceLotId())
                .buyerId(entity.getBuyerId())
                .quantity(entity.getQuantity())
                .unit(entity.getUnit())
                .status(entity.getStatus())
                .idempotencyKey(entity.getIdempotencyKey())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
