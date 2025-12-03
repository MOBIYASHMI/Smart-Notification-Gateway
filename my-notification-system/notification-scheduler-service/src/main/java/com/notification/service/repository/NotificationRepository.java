package com.notification.service.repository;

import com.notification.service.model.Notification;
import com.notification.service.model.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification,Long> {
    List<Notification> findByStatusAndScheduledAtBefore(Status status, Instant currentTime);
    List<Notification> findByStatus(Status status);
//    List<Notification> findByStatusAndScheduledAtBeforeAndAttemptsLessThan(
//            Status status,
//            Instant currentTime,
//            int maxAttempts
//    );
}
