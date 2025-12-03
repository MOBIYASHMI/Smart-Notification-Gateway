package com.notification.sender.repository;


import com.notification.sender.model.DeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryLogRepository extends JpaRepository<DeliveryLog,Long> {
}
