//package com.notification.service.config;
//
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.scheduling.annotation.EnableAsync;
//import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
//
//import java.util.concurrent.Executor;
//
//@Configuration
//@EnableAsync
//public class AsyncConfig {
//    @Bean(name = "notificationExecutor")
//    public Executor taskExecutor(){
//        ThreadPoolTaskExecutor executor=new ThreadPoolTaskExecutor();
//        executor.setCorePoolSize(5);    // minimum number of threads
//        executor.setMaxPoolSize(10);    // maximum number of threads
//        executor.setQueueCapacity(50);  // queued task before new thread is created
//        executor.setThreadNamePrefix("notif-async-");
//        executor.initialize();
//        return executor;
//    }
//
//}
