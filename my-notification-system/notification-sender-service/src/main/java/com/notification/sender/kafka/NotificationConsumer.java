package com.notification.sender.kafka;

import com.notification.sender.dto.NotificationMessage;
import com.notification.sender.model.DeliveryLog;
import com.notification.sender.model.DeliveryStatus;
import com.notification.sender.repository.DeliveryLogRepository;
import com.notification.sender.service.NotificationSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes notification events published by the scheduler service.
 * <p>
 * Retries are handled by the container's {@link org.springframework.kafka.listener.DefaultErrorHandler}
 * (see {@link KafkaConsumerConfig}), not inside this listener — exceptions
 * simply propagate and the container drives exponential backoff and,
 * eventually, dead-letter publication. This keeps the listener thread from
 * blocking on {@code Thread.sleep} across retries.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final DeliveryLogRepository deliveryLogRepository;
    private final NotificationSenderService notificationSenderService;

    public NotificationConsumer(DeliveryLogRepository deliveryLogRepository,
                                 NotificationSenderService notificationSenderService) {
        this.deliveryLogRepository = deliveryLogRepository;
        this.notificationSenderService = notificationSenderService;
    }

    @KafkaListener(topics = "notifications.send")
    public void consume(NotificationMessage message) {
        DeliveryLog deliveryLog = deliveryLogRepository.findByNotificationId(message.getId())
                .orElseGet(() -> newDeliveryLog(message));

        deliveryLog.setAttempts(deliveryLog.getAttempts() + 1);
        deliveryLog.setStatus(DeliveryStatus.RETRYING);
        deliveryLogRepository.save(deliveryLog);

        log.info("Attempt {} for notification id={}", deliveryLog.getAttempts(), message.getId());

        // Any exception here propagates to the container's error handler,
        // which retries with backoff and eventually routes to the DLT.
        notificationSenderService.send(message);

        deliveryLog.setStatus(DeliveryStatus.SENT);
        deliveryLog.setSentAt(Instant.now());
        deliveryLogRepository.save(deliveryLog);
    }

    private DeliveryLog newDeliveryLog(NotificationMessage message) {
        DeliveryLog deliveryLog = new DeliveryLog();
        deliveryLog.setNotificationId(message.getId());
        deliveryLog.setRecipient(message.getRecipient());
        deliveryLog.setChannel(message.getChannel());
        deliveryLog.setMessage(message.getMessage());
        deliveryLog.setAttempts(0);
        return deliveryLog;
    }
}
