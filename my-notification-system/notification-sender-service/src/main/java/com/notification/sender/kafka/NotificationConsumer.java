package com.notification.sender.kafka;

import com.notification.sender.dto.NotificationMessage;
import com.notification.sender.model.DeliveryLog;
import com.notification.sender.model.DeliveryStatus;
import com.notification.sender.repository.DeliveryLogRepository;
import com.notification.sender.service.NotificationSenderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class NotificationConsumer {

    @Autowired
    private DeliveryLogRepository repo;

    @Autowired
    private NotificationSenderService notificationSenderService;

    /**
     * KafkaListener automatically runs in background threads.
     *
     * groupId ensures:
     * - One message is processed by ONE instance
     * - If we scale this service, each instance gets different messages
     */

    @KafkaListener(
            topics = "notifications.send"
    )
    public void consume(NotificationMessage message){
        DeliveryLog log = new DeliveryLog();

        log.setNotificationId(message.getId());
        log.setRecipient(message.getRecipient());
        log.setChannel(message.getChannel());
        log.setMessage(message.getMessage());
        log.setSentAt(null);
        log.setAttempts(0);
        log.setStatus(DeliveryStatus.RETRYING);

        repo.save(log);

        processWithRetry(log);
    }

    public void processWithRetry(DeliveryLog log){
        int attempt=log.getAttempts()+1;
        log.setAttempts(attempt);

        try{
            System.out.println("Attempt " + attempt + " sending to " + log.getRecipient());

            // simulate sending logic
            Thread.sleep(500);

            // success
            log.setStatus(DeliveryStatus.SENT);
            log.setSentAt(Instant.now());
            repo.save(log);
        } catch (Exception e) {
            if(attempt>=5){
                log.setStatus(DeliveryStatus.FAILED);
                log.setErrorMessage(e.getMessage());
                repo.save(log);
                return;
            }

            // exponential backoff
            long delay=5000L * (long)Math.pow(2,attempt-1);

            try {
                Thread.sleep(delay);
            }catch (Exception ignored){
            }

            repo.save(log);
            processWithRetry(log);
        }
    }

}
