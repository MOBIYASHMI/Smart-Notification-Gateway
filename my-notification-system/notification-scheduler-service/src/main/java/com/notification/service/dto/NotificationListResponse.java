package com.notification.service.dto;

import java.util.List;

/**
 * Response shape for list endpoints (/api/due, /api/pending) — the count is
 * included so clients don't have to compute it from an array length.
 */
public class NotificationListResponse {

    private int count;
    private List<NotificationResponse> notifications;

    public NotificationListResponse() {
    }

    public NotificationListResponse(List<NotificationResponse> notifications) {
        this.notifications = notifications;
        this.count = notifications.size();
    }

    public int getCount() {
        return count;
    }

    public List<NotificationResponse> getNotifications() {
        return notifications;
    }
}
