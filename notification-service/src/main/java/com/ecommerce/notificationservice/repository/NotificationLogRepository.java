package com.ecommerce.notificationservice.repository;

import com.ecommerce.notificationservice.entity.NotificationLog;
import com.ecommerce.notificationservice.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * NotificationLogRepository for handling database operations for NotificationLog entity.
 */
@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findByOrderId(Long orderId);

    List<NotificationLog> findByCustomerId(Long customerId);

    List<NotificationLog> findByStatus(NotificationStatus status);

    @Query("SELECT n FROM NotificationLog n WHERE n.orderId = :orderId AND n.status = :status")
    List<NotificationLog> findByOrderIdAndStatus(@Param("orderId") Long orderId,
                                                  @Param("status") NotificationStatus status);

    @Query("SELECT n FROM NotificationLog n WHERE n.status = :status AND n.retryCount < :maxRetries")
    List<NotificationLog> findFailedNotificationsForRetry(@Param("status") NotificationStatus status,
                                                          @Param("maxRetries") Integer maxRetries);

    @Query("SELECT COUNT(n) FROM NotificationLog n WHERE n.status = :status AND n.createdAt BETWEEN :startDate AND :endDate")
    long countByStatusAndDateRange(@Param("status") NotificationStatus status,
                                    @Param("startDate") LocalDateTime startDate,
                                    @Param("endDate") LocalDateTime endDate);

}

