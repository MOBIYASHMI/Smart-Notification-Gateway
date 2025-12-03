package com.notification.service.controller;

import com.notification.service.model.Notification;
import com.notification.service.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    // POST /notify - schedule a new notification
    @PostMapping("/notify")
    public ResponseEntity<Map<String,Object>> createNotification(@RequestBody Notification notification){
        Notification savedNotification=notificationService.scheduleNotification(notification);
        Map<String,Object> response=new HashMap<>();
        response.put("message","Notification scheduled successfully!");
        response.put("data",savedNotification);
        return ResponseEntity.ok(response);
    }

    // GET /pending - fetch unsent notifications which has crossed due time
    @GetMapping("/due")
    public ResponseEntity<Map<String,Object>> getDueNotifications(){
        List<Notification> dueList=notificationService.getDueNotifications();
        Map<String,Object> response=new HashMap<>();
        response.put("count",dueList.size());
        response.put("status","DUE_TO_SEND");
        response.put("notifications",dueList);
        return ResponseEntity.ok(response);
    }

    // GET /pending - fetch all PENDING notifications
    @GetMapping("/pending")
    public ResponseEntity<Map<String,Object>> getPendingNotifications(){
        List<Notification> pendingList=notificationService.getPendingNotifications();
        Map<String,Object> response=new HashMap<>();
        response.put("count",pendingList.size());
        response.put("status","Pending");
        response.put("notifications",pendingList);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bulk")
    public List<Notification> addBulkNotifications(@RequestBody List<Notification> notifications){
//        return notifications.stream().map(notification -> notificationService.scheduleNotification(notification)).collect(Collectors.toList());
        return notifications.stream().map(notificationService::scheduleNotification).collect(Collectors.toList()); // simple way to write the above line
    }
}
