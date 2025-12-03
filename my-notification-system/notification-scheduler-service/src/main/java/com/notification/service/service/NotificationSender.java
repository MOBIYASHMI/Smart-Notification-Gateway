//package com.notification.service.service;
//
//import com.notification.service.model.Notification;
//import com.notification.service.model.Status;
//import com.notification.service.repository.NotificationRepository;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.scheduling.annotation.Async;
//import org.springframework.stereotype.Service;
//
//import java.time.Instant;
//
//@Service
//public class NotificationSender {
//
//    private static final int BASE_BACKOFF_SECONDS=10;
//
//    @Autowired
//    private NotificationRepository notificationRepository;
//
//    @Async("notificationExecutor")  // Runs each notification on a separate thread
//    public void send(Notification notification,int MAX_ATTEMPTS){
//        String thread=Thread.currentThread().getName();
//        Instant start=Instant.now();
//        System.out.printf("[%s] START sending to %s | Message: %s | at %s%n",
//                thread, notification.getRecipient(), notification.getMessage(), start);
//        try {
////            System.out.println(Thread.currentThread().getName()+" sending to "+notification.getRecipient()
////            +" via "+notification.getChannel()+" | Message: "+notification.getMessage());
//
//            // simulate delay (like an email API call) // Simulate 3 seconds of work to show overlap
//            Thread.sleep(2000);
//            notification.setStatus(Status.SENT);
//            notification.setSentAt(Instant.now());
//            notification.setAttempts(notification.getAttempts()+1);
//
//            System.out.printf("[%s] DONE  sending to %s at %s%n",thread,notification.getRecipient(),
//                    notification.getSentAt());
//        } catch (Exception e) {
//            notification.setAttempts(notification.getAttempts()+1);
//            if(notification.getAttempts()>=MAX_ATTEMPTS){
//                notification.setStatus(Status.FAILED);
//            }else{
//                long backoff=BASE_BACKOFF_SECONDS * (long)Math.pow(2,notification.getAttempts());
//                notification.setScheduledAt(Instant.now().plusSeconds(backoff));
//                notification.setStatus(Status.PENDING);
//            }
//
//            System.err.printf("[%s] FAILED sending to %s : %s%n",thread,notification.getRecipient(),
//                    e.getMessage());
//        }finally {
//            notificationRepository.save(notification);
//        }
//    }
//}
