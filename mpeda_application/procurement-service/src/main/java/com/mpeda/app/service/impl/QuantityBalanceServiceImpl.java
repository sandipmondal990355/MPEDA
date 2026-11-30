package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.InitializeBalanceRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.QuantityBalanceResponse;
import com.mpeda.app.dto.response.QuantityLedgerResponse;
import com.mpeda.app.entity.QuantityBalanceEntity;
import com.mpeda.app.entity.QuantityLedgerEntity;
import com.mpeda.app.entity.enums.LedgerEntryType;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.repository.QuantityBalanceRepository;
import com.mpeda.app.repository.QuantityLedgerRepository;
import com.mpeda.app.service.QuantityBalanceService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuantityBalanceServiceImpl implements QuantityBalanceService {

    private final QuantityBalanceRepository quantityBalanceRepository;
    private final QuantityLedgerRepository quantityLedgerRepository;

    @Override
    @Transactional(readOnly = true)
    public List<QuantityBalanceResponse> getQuantityBalances(UUID sourceLotId, String sourceType, UUID sourceId, UUID speciesId) {
        log.debug("Fetching quantity balances for sourceLotId: {}, sourceType: {}, sourceId: {}, speciesId: {}",
                sourceLotId, sourceType, sourceId, speciesId);

        if (sourceLotId != null) {
            return quantityBalanceRepository.findBySourceLotId(sourceLotId)
                    .map(this::mapToBalanceResponse)
                    .map(List::of)
                    .orElseGet(List::of);
        }

        return quantityBalanceRepository.findAll().stream()
                .map(this::mapToBalanceResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public QuantityBalanceResponse initializeBalance(InitializeBalanceRequest request) {
        log.info("Initializing quantity balance for source lot: {} with initial total quantity: {}",
                request.getSourceLotId(), request.getTotalQuantity());

        if (quantityBalanceRepository.findBySourceLotId(request.getSourceLotId()).isPresent()) {
            throw new ConflictException("Quantity balance record already exists for source lot: " + request.getSourceLotId());
        }

        QuantityBalanceEntity balance = QuantityBalanceEntity.builder()
                .sourceLotId(request.getSourceLotId())
                .totalQuantity(request.getTotalQuantity())
                .reservedQuantity(BigDecimal.ZERO)
                .allocatedQuantity(BigDecimal.ZERO)
                .availableQuantity(request.getTotalQuantity())
                .build();

        QuantityBalanceEntity saved = quantityBalanceRepository.save(balance);

        QuantityLedgerEntity ledger = QuantityLedgerEntity.builder()
                .sourceLotId(request.getSourceLotId())
                .entryType(LedgerEntryType.ADJUST)
                .quantity(request.getTotalQuantity())
                .balanceAfter(request.getTotalQuantity())
                .build();
        quantityLedgerRepository.save(ledger);

        log.info("Quantity balance initialized successfully for lot: {}", saved.getSourceLotId());
        return mapToBalanceResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<QuantityLedgerResponse> getQuantityLedger(
            UUID sourceLotId,
            OffsetDateTime dateFrom,
            OffsetDateTime dateTo,
            int page,
            int size
    ) {
        log.debug("Fetching quantity ledger - sourceLotId: {}, dateFrom: {}, dateTo: {}, page: {}, size: {}",
                sourceLotId, dateFrom, dateTo, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<QuantityLedgerEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (sourceLotId != null) {
                predicates.add(cb.equal(root.get("sourceLotId"), sourceLotId));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), dateTo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<QuantityLedgerEntity> resultPage = quantityLedgerRepository.findAll(spec, pageable);
        List<QuantityLedgerResponse> responses = resultPage.getContent().stream()
                .map(this::mapToLedgerResponse)
                .collect(Collectors.toList());

        return PagedResponse.<QuantityLedgerResponse>builder()
                .content(responses)
                .pageNumber(resultPage.getNumber())
                .pageSize(resultPage.getSize())
                .totalElements(resultPage.getTotalElements())
                .totalPages(resultPage.getTotalPages())
                .isLast(resultPage.isLast())
                .build();
    }

    private QuantityBalanceResponse mapToBalanceResponse(QuantityBalanceEntity entity) {
        return QuantityBalanceResponse.builder()
                .id(entity.getId())
                .sourceLotId(entity.getSourceLotId())
                .totalQuantity(entity.getTotalQuantity())
                .reservedQuantity(entity.getReservedQuantity())
                .allocatedQuantity(entity.getAllocatedQuantity())
                .availableQuantity(entity.getAvailableQuantity())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private QuantityLedgerResponse mapToLedgerResponse(QuantityLedgerEntity entity) {
        return QuantityLedgerResponse.builder()
                .id(entity.getId())
                .sourceLotId(entity.getSourceLotId())
                .allocationId(entity.getAllocation() != null ? entity.getAllocation().getId() : null)
                .entryType(entity.getEntryType())
                .quantity(entity.getQuantity())
                .balanceAfter(entity.getBalanceAfter())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
