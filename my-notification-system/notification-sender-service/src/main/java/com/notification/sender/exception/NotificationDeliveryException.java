package com.notification.sender.exception;

/**
 * Thrown when a simulated delivery attempt fails. Propagating this out of
 * the {@code @KafkaListener} lets the container's error handler drive
 * retry/backoff and, eventually, dead-letter publication.
 */
public class NotificationDeliveryException extends RuntimeException {

    public NotificationDeliveryException(String message) {
        super(message);
    }
}
