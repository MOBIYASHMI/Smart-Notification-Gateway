package com.notification.sender.service;

import com.notification.sender.dto.NotificationMessage;
import com.notification.sender.exception.NotificationDeliveryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Simulates handing a notification off to a real email/SMS/push provider.
 * A configurable failure rate lets the retry + dead-letter pipeline be
 * exercised without needing a real, flaky external provider.
 */
@Service
public class NotificationSenderService {

    private static final Logger log = LoggerFactory.getLogger(NotificationSenderService.class);

    private final double simulatedFailureRate;

    public NotificationSenderService(
            @Value("${notification.sender.simulated-failure-rate:0.2}") double simulatedFailureRate) {
        this.simulatedFailureRate = simulatedFailureRate;
    }

    public void send(NotificationMessage message) {
        log.info("Dispatching notification id={} to {} via {}",
                message.getId(), message.getRecipient(), message.getChannel());

        if (ThreadLocalRandom.current().nextDouble() < simulatedFailureRate) {
            throw new NotificationDeliveryException(
                    "Simulated provider failure for notification id=" + message.getId());
        }

        log.info("Delivered notification id={} to {}", message.getId(), message.getRecipient());
    }
}
