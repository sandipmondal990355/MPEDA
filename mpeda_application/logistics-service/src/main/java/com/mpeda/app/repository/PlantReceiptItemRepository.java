package com.mpeda.app.repository;

import com.mpeda.app.entity.PlantReceiptItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlantReceiptItemRepository extends JpaRepository<PlantReceiptItem, UUID> {

    List<PlantReceiptItem> findByReceiptId(UUID receiptId);
}
