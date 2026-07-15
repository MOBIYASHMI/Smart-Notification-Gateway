package com.notification.service.controller;

import com.notification.service.dto.ApiResponse;
import com.notification.service.dto.NotificationListResponse;
import com.notification.service.dto.NotificationRequest;
import com.notification.service.dto.NotificationResponse;
import com.notification.service.model.Notification;
import com.notification.service.service.NotificationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // POST /api/notify - schedule a new notification
    @PostMapping("/notify")
    public ResponseEntity<ApiResponse<NotificationResponse>> createNotification(
            @Valid @RequestBody NotificationRequest request) {
        Notification saved = notificationService.scheduleNotification(toEntity(request));
        log.info("Scheduled notification id={} for recipient={}", saved.getId(), saved.getRecipient());
        return ResponseEntity.ok(ApiResponse.of("Notification scheduled successfully", NotificationResponse.from(saved)));
    }

    // POST /api/bulk - schedule multiple notifications at once
    @PostMapping("/bulk")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> addBulkNotifications(
            @Valid @RequestBody List<NotificationRequest> requests) {
        List<NotificationResponse> saved = requests.stream()
                .map(this::toEntity)
                .map(notificationService::scheduleNotification)
                .map(NotificationResponse::from)
                .toList();
        log.info("Scheduled {} notifications via bulk request", saved.size());
        return ResponseEntity.ok(ApiResponse.of(saved.size() + " notifications scheduled successfully", saved));
    }

    // GET /api/due - notifications that are PENDING and past their scheduled time
    @GetMapping("/due")
    public ResponseEntity<NotificationListResponse> getDueNotifications() {
        List<NotificationResponse> due = notificationService.getDueNotifications().stream()
                .map(NotificationResponse::from)
                .toList();
        return ResponseEntity.ok(new NotificationListResponse(due));
    }

    // GET /api/pending - all PENDING notifications, regardless of scheduled time
    @GetMapping("/pending")
    public ResponseEntity<NotificationListResponse> getPendingNotifications() {
        List<NotificationResponse> pending = notificationService.getPendingNotifications().stream()
                .map(NotificationResponse::from)
                .toList();
        return ResponseEntity.ok(new NotificationListResponse(pending));
    }

    private Notification toEntity(NotificationRequest request) {
        Notification notification = new Notification();
        notification.setRecipient(request.getRecipient());
        notification.setChannel(request.getChannel());
        notification.setMessage(request.getMessage());
        notification.setScheduledAt(request.getScheduledAt());
        return notification;
    }
}
