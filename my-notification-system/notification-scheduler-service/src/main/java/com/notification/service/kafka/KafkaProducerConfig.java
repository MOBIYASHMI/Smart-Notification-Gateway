//package com.notification.service.kafka;
//
//import org.apache.kafka.clients.producer.ProducerConfig;
//import org.apache.kafka.common.serialization.StringSerializer;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.kafka.core.DefaultKafkaProducerFactory;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.kafka.core.ProducerFactory;
//
//
//import java.util.HashMap;
//import java.util.Map;
//
//@Configuration
//public class KafkaProducerConfig {
//
//    /**
//     * 1) Producer configuration map
//     * This tells Spring Kafka HOW to connect to Kafka and HOW to serialize data.
//     */
//    @Bean
//    public Map<String, Object> producerConfigs() {
//        Map<String, Object> props = new HashMap<>();
//
//        // Kafka broker address (in real world this is multiple brokers)
//        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "kafka:9092");
//
//        // Kafka stores keys and values as byte arrays → we tell it to convert Strings to bytes
//        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
//        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
//
//        return props;
//    }
//
//    /**
//     * 2) ProducerFactory
//     * Creates Kafka producers using the above config.
//     */
//    @Bean
//    public ProducerFactory<String, String> producerFactory() {
//        return new DefaultKafkaProducerFactory<>(producerConfigs());
//    }
//
//    /**
//     * 3) KafkaTemplate
//     * High level abstraction used in our code to send messages.
//     * Equivalent to:
//     *   producer.send(new ProducerRecord(...))
//     */
//    @Bean
//    public KafkaTemplate<String, String> kafkaTemplate() {
//        return new KafkaTemplate<>(producerFactory());
//    }
//}
//
//// BOOTSTRAP_SERVERS_CONFIG points to localhost:9092 — matches Docker Compose below.
//
//// VALUE_SERIALIZER_CLASS_CONFIG uses Spring Kafka’s JSON serializer so we can send POJOs (or DTOs) directly.