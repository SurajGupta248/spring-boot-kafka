package com.ecommerce.inventoryservice.repository;

import com.ecommerce.inventoryservice.entity.InventoryLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * InventoryLogRepository for handling database operations for InventoryLog entity.
 */
@Repository
public interface InventoryLogRepository extends JpaRepository<InventoryLog, Long> {

    List<InventoryLog> findByProductId(Long productId);

    List<InventoryLog> findByOrderId(Long orderId);

    @Query("SELECT il FROM InventoryLog il WHERE il.productId = :productId AND il.createdAt BETWEEN :startDate AND :endDate")
    List<InventoryLog> findByProductIdAndDateRange(@Param("productId") Long productId,
                                                    @Param("startDate") LocalDateTime startDate,
                                                    @Param("endDate") LocalDateTime endDate);

    @Query("SELECT il FROM InventoryLog il WHERE il.status = :status")
    List<InventoryLog> findByStatus(@Param("status") String status);

}

