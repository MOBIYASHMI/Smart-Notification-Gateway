package com.notification.service.dto;

import com.notification.service.model.Notification;
import com.notification.service.model.Status;

import java.time.Instant;

/**
 * Outbound representation of a scheduled notification, decoupled from the
 * JPA entity so persistence details never leak through the API.
 */
public class NotificationResponse {

    private Long id;
    private String recipient;
    private String channel;
    private String message;
    private Instant scheduledAt;
    private Instant createdAt;
    private Status status;

    public NotificationResponse() {
    }

    public static NotificationResponse from(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.id = notification.getId();
        response.recipient = notification.getRecipient();
        response.channel = notification.getChannel();
        response.message = notification.getMessage();
        response.scheduledAt = notification.getScheduledAt();
        response.createdAt = notification.getCreatedAt();
        response.status = notification.getStatus();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getChannel() {
        return channel;
    }

    public String getMessage() {
        return message;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Status getStatus() {
        return status;
    }
}
