package com.notification.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling	// This activates Spring's scheduler support
@EnableAsync		// Enables asynchronous method execution
public class SmartNotificationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(SmartNotificationServiceApplication.class, args);
	}

}
