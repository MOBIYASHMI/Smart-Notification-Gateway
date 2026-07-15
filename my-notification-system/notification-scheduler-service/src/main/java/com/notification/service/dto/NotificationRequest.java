package com.notification.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/**
 * Inbound payload for scheduling a notification. Kept separate from the
 * {@code Notification} JPA entity so the REST contract doesn't change every
 * time the persistence model does.
 */
public class NotificationRequest {

    @NotBlank(message = "recipient is required")
    private String recipient;

    @NotBlank(message = "channel is required")
    private String channel;

    @NotBlank(message = "message is required")
    private String message;

    @NotNull(message = "scheduledAt is required")
    private Instant scheduledAt;

    public NotificationRequest() {
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(Instant scheduledAt) {
        this.scheduledAt = scheduledAt;
    }
}
