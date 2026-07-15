package com.notification.service.model;

public enum Status {
    PENDING,     // waiting to be picked up by the scheduled publisher
    PUBLISHED    // handed off to Kafka; the sender service now owns delivery tracking
}
