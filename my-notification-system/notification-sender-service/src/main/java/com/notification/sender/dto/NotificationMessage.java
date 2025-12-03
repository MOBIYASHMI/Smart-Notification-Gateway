package com.notification.sender.dto;


import java.time.Instant;

public class NotificationMessage {
    private Long id;
    private String recipient;
    private String channel;
    private String message;
    private Instant scheduledAt;

    public NotificationMessage() {
    }

    public NotificationMessage(Long id, String recipient, String channel, String message, Instant scheduledAt) {
        this.id = id;
        this.recipient = recipient;
        this.channel = channel;
        this.message = message;
        this.scheduledAt = scheduledAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

/*
Why?
Because Kafka will send this JSON to the sender service.
You must deserialize the same structure.
*/