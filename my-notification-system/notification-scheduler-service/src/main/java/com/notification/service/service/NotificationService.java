package com.notification.service.service;

import com.notification.service.dto.NotificationMessage;
import com.notification.service.model.Notification;
import com.notification.service.model.Status;
import com.notification.service.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String TOPIC = "notifications.send";

    private final NotificationRepository notificationRepository;
    private final KafkaTemplate<String, NotificationMessage> kafkaTemplate;

    public NotificationService(NotificationRepository notificationRepository,
                                KafkaTemplate<String, NotificationMessage> kafkaTemplate) {
        this.notificationRepository = notificationRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    // store a new notification
    public Notification scheduleNotification(Notification notification){
        notification.setStatus(Status.PENDING);
        notification.setCreatedAt(Instant.now());
        return notificationRepository.save(notification);
    }

    // Fetch all pending notifications irrespective of time
    public List<Notification> getPendingNotifications(){
        return notificationRepository.findByStatus(Status.PENDING);
    }

    // Fetch all pending notifications that are due for sending
    public List<Notification> getDueNotifications(){
        return notificationRepository.findByStatusAndScheduledAtBefore(Status.PENDING,Instant.now());
    }

    // Background scheduler - runs every 10 seconds, publishing due notifications to Kafka
    @Scheduled(fixedRate = 10000)
    public void publishDueNotifications(){
        List<Notification> dueList=getDueNotifications();

        if(dueList.isEmpty()) return;

        log.info("Publishing {} due notifications to Kafka topic '{}'", dueList.size(), TOPIC);

        for( Notification notification:dueList){
            try {
                NotificationMessage message=new NotificationMessage(
                        notification.getId(),notification.getRecipient(),notification.getChannel(),notification.getMessage(),notification.getScheduledAt()
                );
                kafkaTemplate.send(TOPIC, String.valueOf(notification.getId()), message);

                // Mark as published so scheduler doesn't re-publish
                notification.setStatus(Status.PUBLISHED);
                notificationRepository.save(notification);
            } catch (Exception e) {
                // Leave the notification PENDING so the next scheduler run retries the publish
                log.error("Failed to publish notification id={}", notification.getId(), e);
            }
        }
    }

}
