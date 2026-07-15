package com.notification.sender.repository;


import com.notification.sender.model.DeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeliveryLogRepository extends JpaRepository<DeliveryLog,Long> {
    Optional<DeliveryLog> findByNotificationId(Long notificationId);
}
