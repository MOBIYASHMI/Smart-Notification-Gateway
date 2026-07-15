package com.notification.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling	// Activates the @Scheduled polling job that publishes due notifications to Kafka
public class NotificationSchedulerServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationSchedulerServiceApplication.class, args);
	}

}
