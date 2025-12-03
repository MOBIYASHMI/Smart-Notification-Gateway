package com.notification.sender.service;

import com.notification.sender.dto.NotificationMessage;
import org.springframework.stereotype.Service;

@Service
public class NotificationSenderService {
    /**
     * This is where real email/SMS/push integrations will go.
     * For now, we simulate sending.
     */
    public void processNotification(NotificationMessage message){
        System.out.println("Sending to " + message.getRecipient() +
                " via " + message.getChannel() +
                " | Message: " + message.getMessage());
    }
}
