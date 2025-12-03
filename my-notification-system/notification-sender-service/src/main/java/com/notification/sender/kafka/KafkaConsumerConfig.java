//package com.example.notification_sender_service.kafka;
//
//import com.example.notification_sender_service.dto.NotificationMessage;
//import org.apache.kafka.clients.consumer.ConsumerConfig;
//import org.apache.kafka.common.serialization.StringDeserializer;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
//import org.springframework.kafka.core.ConsumerFactory;
//import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
//import org.springframework.kafka.support.serializer.JsonDeserializer;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@Configuration
//public class KafkaConsumerConfig {
//    /**
//     * 1) Consumer configuration map
//     * This tells Spring HOW TO CONNECT TO KAFKA and HOW TO DESERIALIZE messages.
//     */
//    @Bean
//    public ConsumerFactory<String, NotificationMessage> consumerFactory(){
//        JsonDeserializer<NotificationMessage> deserializer=new JsonDeserializer<>(NotificationMessage.class);
//        deserializer.addTrustedPackages("*");
//
//        Map<String, Object> config=new HashMap<>();
//        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,"kafka:9092");
//        config.put(ConsumerConfig.GROUP_ID_CONFIG,"notification-sender-group");
//        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
//        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,deserializer);
//        return new DefaultKafkaConsumerFactory<>(config,new StringDeserializer(),deserializer);
//    }
//
//    /**
//     * 2) Listener container
//     * This creates the background thread that listens to Kafka.
//     */
//    @Bean
//    public ConcurrentKafkaListenerContainerFactory<String, NotificationMessage> kafkaListenerContainerFactory(){
//        ConcurrentKafkaListenerContainerFactory<String, NotificationMessage> factory=
//                new ConcurrentKafkaListenerContainerFactory<>();
//        factory.setConsumerFactory(consumerFactory());
//        return factory;
//    }
//}
