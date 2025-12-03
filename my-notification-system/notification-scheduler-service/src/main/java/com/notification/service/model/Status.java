package com.notification.service.model;

public enum Status {
    PENDING,            // waiting to be sent
//    DUE,                // scheduledAt <= now (optional)
    PUBLISHED,          // published to Kafka for consumption
//    SENT,               // successfully sent
//    FAILED              // tried and failed (maybe retry later)
}
