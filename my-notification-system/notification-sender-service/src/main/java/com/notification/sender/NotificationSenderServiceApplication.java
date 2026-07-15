package com.notification.sender;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class NotificationSenderServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationSenderServiceApplication.class, args);
	}

}
