package com.mpeda.app.service.impl;

import com.mpeda.app.dto.request.AddProcurementItemRequest;
import com.mpeda.app.dto.request.AttachEvidenceRequest;
import com.mpeda.app.dto.request.CreateProcurementRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.ProcurementItemResponse;
import com.mpeda.app.dto.response.ProcurementResponse;
import com.mpeda.app.dto.response.PurchaseEvidenceResponse;
import com.mpeda.app.entity.ProcurementEntity;
import com.mpeda.app.entity.ProcurementItemEntity;
import com.mpeda.app.entity.PurchaseEvidenceEntity;
import com.mpeda.app.entity.enums.ProcurementStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.repository.ProcurementItemRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.repository.PurchaseEvidenceRepository;
import com.mpeda.app.service.ProcurementService;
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

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcurementServiceImpl implements ProcurementService {

    private final ProcurementRepository procurementRepository;
    private final ProcurementItemRepository procurementItemRepository;
    private final PurchaseEvidenceRepository purchaseEvidenceRepository;

    @Override
    @Transactional
    public ProcurementResponse createProcurement(CreateProcurementRequest request) {
        log.info("Creating new procurement for sellerId: {}, buyerId: {}, lotId: {}",
                request.getSellerId(), request.getBuyerId(), request.getLotId());

        String procurementNo = request.getProcurementNo();
        if (procurementNo != null && !procurementNo.isBlank()) {
            if (procurementRepository.existsByProcurementNo(procurementNo.trim())) {
                log.warn("Procurement number {} already exists", procurementNo);
                throw new ConflictException("Procurement number " + procurementNo + " already exists");
            }
            procurementNo = procurementNo.trim();
        } else {
            procurementNo = "PROC-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }

        OffsetDateTime procDate = request.getProcurementDate() != null ? request.getProcurementDate() : OffsetDateTime.now();

        ProcurementEntity procurement = ProcurementEntity.builder()
                .procurementNo(procurementNo)
                .sellerId(request.getSellerId())
                .buyerId(request.getBuyerId())
                .procurementDate(procDate)
                .status(ProcurementStatus.DRAFT)
                .build();

        ProcurementItemEntity initialItem = ProcurementItemEntity.builder()
                .lotId(request.getLotId())
                .quantity(request.getQuantity())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit().trim() : "KG")
                .build();

        procurement.addItem(initialItem);
        ProcurementEntity saved = procurementRepository.save(procurement);

        log.info("Procurement created successfully with id: {} and number: {}", saved.getId(), saved.getProcurementNo());
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProcurementResponse> searchProcurements(
            UUID buyerId,
            UUID sellerId,
            ProcurementStatus status,
            OffsetDateTime dateFrom,
            OffsetDateTime dateTo,
            int page,
            int size
    ) {
        log.debug("Searching procurements - buyerId: {}, sellerId: {}, status: {}, dateFrom: {}, dateTo: {}, page: {}, size: {}",
                buyerId, sellerId, status, dateFrom, dateTo, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "procurementDate"));

        Specification<ProcurementEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (buyerId != null) {
                predicates.add(cb.equal(root.get("buyerId"), buyerId));
            }
            if (sellerId != null) {
                predicates.add(cb.equal(root.get("sellerId"), sellerId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("procurementDate"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("procurementDate"), dateTo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ProcurementEntity> resultPage = procurementRepository.findAll(spec, pageable);
        List<ProcurementResponse> responses = resultPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PagedResponse.<ProcurementResponse>builder()
                .content(responses)
                .pageNumber(resultPage.getNumber())
                .pageSize(resultPage.getSize())
                .totalElements(resultPage.getTotalElements())
                .totalPages(resultPage.getTotalPages())
                .isLast(resultPage.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ProcurementResponse getProcurementById(UUID id) {
        log.debug("Fetching procurement by id: {}", id);
        ProcurementEntity entity = procurementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Procurement not found with id: " + id));
        return mapToResponse(entity);
    }

    @Override
    @Transactional
    public ProcurementItemResponse addProcurementItem(UUID procurementId, AddProcurementItemRequest request) {
        log.info("Adding item to procurement id: {}, lotId: {}, quantity: {}", procurementId, request.getLotId(), request.getQuantity());

        ProcurementEntity procurement = procurementRepository.findById(procurementId)
                .orElseThrow(() -> new ResourceNotFoundException("Procurement not found with id: " + procurementId));

        if (procurement.getStatus() == ProcurementStatus.CANCELLED || procurement.getStatus() == ProcurementStatus.CLOSED) {
            throw new BadRequestException("Cannot add items to procurement with status " + procurement.getStatus());
        }

        ProcurementItemEntity item = ProcurementItemEntity.builder()
                .procurement(procurement)
                .lotId(request.getLotId())
                .quantity(request.getQuantity())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit().trim() : "KG")
                .build();

        ProcurementItemEntity savedItem = procurementItemRepository.save(item);
        log.info("Procurement item added successfully with id: {}", savedItem.getId());

        return ProcurementItemResponse.builder()
                .id(savedItem.getId())
                .procurementId(procurement.getId())
                .lotId(savedItem.getLotId())
                .quantity(savedItem.getQuantity())
                .unit(savedItem.getUnit())
                .build();
    }

    @Override
    @Transactional
    public PurchaseEvidenceResponse attachEvidence(UUID procurementId, AttachEvidenceRequest request) {
        log.info("Attaching evidence to procurement id: {}, documentId: {}, type: {}",
                procurementId, request.getDocumentId(), request.getDocumentType());

        ProcurementEntity procurement = procurementRepository.findById(procurementId)
                .orElseThrow(() -> new ResourceNotFoundException("Procurement not found with id: " + procurementId));

        PurchaseEvidenceEntity evidence = PurchaseEvidenceEntity.builder()
                .procurement(procurement)
                .documentId(request.getDocumentId())
                .documentType(request.getDocumentType().trim())
                .build();

        PurchaseEvidenceEntity saved = purchaseEvidenceRepository.save(evidence);
        log.info("Purchase evidence attached successfully with id: {}", saved.getId());

        return PurchaseEvidenceResponse.builder()
                .id(saved.getId())
                .procurementId(procurement.getId())
                .documentId(saved.getDocumentId())
                .documentType(saved.getDocumentType())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    private ProcurementResponse mapToResponse(ProcurementEntity entity) {
        List<ProcurementItemResponse> items = entity.getItems() != null
                ? entity.getItems().stream().map(item -> ProcurementItemResponse.builder()
                        .id(item.getId())
                        .procurementId(entity.getId())
                        .lotId(item.getLotId())
                        .quantity(item.getQuantity())
                        .unit(item.getUnit())
                        .build()).collect(Collectors.toList())
                : new ArrayList<>();

        List<PurchaseEvidenceResponse> evidence = entity.getEvidenceList() != null
                ? entity.getEvidenceList().stream().map(e -> PurchaseEvidenceResponse.builder()
                        .id(e.getId())
                        .procurementId(entity.getId())
                        .documentId(e.getDocumentId())
                        .documentType(e.getDocumentType())
                        .createdAt(e.getCreatedAt())
                        .build()).collect(Collectors.toList())
                : new ArrayList<>();

        return ProcurementResponse.builder()
                .id(entity.getId())
                .procurementNo(entity.getProcurementNo())
                .sellerId(entity.getSellerId())
                .buyerId(entity.getBuyerId())
                .procurementDate(entity.getProcurementDate())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .items(items)
                .evidence(evidence)
                .build();
    }
}
