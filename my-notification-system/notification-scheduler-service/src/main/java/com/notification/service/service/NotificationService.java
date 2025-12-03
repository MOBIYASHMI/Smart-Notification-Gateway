package com.notification.service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notification.service.dto.NotificationMessage;
import com.notification.service.model.Notification;
import com.notification.service.model.Status;
import com.notification.service.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

//    private static final int MAX_ATTEMPTS =5; Removing this. Kafka will handle the retries
    private static final String TOPIC="notifications.send";

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private KafkaTemplate<String, NotificationMessage> kafkaTemplate;

//    @Autowired
//    private ObjectMapper objectMapper;  // <-- ADD THIS
//    @Autowired
//    private NotificationSender notificationSender; Removing this. Kafka will send the messages/notifications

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

//    // Above method doesn't retry after failing. So added new query in this method
//    public List<Notification> getDueNotifications(){
//        return notificationRepository.findByStatusAndScheduledAtBeforeAndAttemptsLessThan(
//                Status.PENDING,
//                Instant.now(),
//                MAX_ATTEMPTS
//        );
//    } Removing this. Kafka will handle the retries and uncommented normal getDueNotifications

    // Background scheduler - runs every 10 seconds
    // This method is now replaced with kafka concept - notification sender is no longer used
//    @Scheduled(fixedRate = 10000)
//    public void sendPendingNotifications(){
//        List<Notification> dueList=getDueNotifications();
//        if(dueList.isEmpty()){
//            return;
//        }
//
//        System.out.println("Processing "+dueList.size()+" due notifications at "+ Instant.now());
//        for (Notification notification:dueList){
//            notificationSender.send(notification,MAX_ATTEMPTS); // Async call
//        }
//    }

    //    Background scheduler - runs every 10 seconds
    @Scheduled(fixedRate = 10000)
    public void publishDueNotifications(){
        List<Notification> dueList=getDueNotifications();

        if(dueList.isEmpty()) return;

        System.out.println("Publishing " + dueList.size() + " notifications to Kafka at " + Instant.now());

        for( Notification notification:dueList){
            try {
                NotificationMessage message=new NotificationMessage(
                        notification.getId(),notification.getRecipient(),notification.getChannel(),notification.getMessage(),notification.getScheduledAt()
                );
//                String json = objectMapper.writeValueAsString(message);
                kafkaTemplate.send("notifications.send", message);
                // Publish to Kafka (key = notification id string)
//              kafkaTemplate.send(TOPIC,String.valueOf(notification.getId()),message);

                // Mark as published so scheduler doesn't re-publish
                notification.setStatus(Status.PUBLISHED);
                notificationRepository.save(notification);
            } catch (Exception e) {
                // If producer fails for this record, leave it PENDING or schedule retry logic on publish
                System.err.println("Failed to publish notification id=" + notification.getId() + " : " + e.getMessage());
                // optionally increment attempts or schedule publish retry by updating scheduledAt
//                notification.setAttempts(notification.getAttempts()+1);
                notificationRepository.save(notification);
            }
        }
    }

}
