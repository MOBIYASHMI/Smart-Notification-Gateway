package com.notification.sender.kafka;

import com.notification.sender.dto.NotificationMessage;
import com.notification.sender.model.DeliveryStatus;
import com.notification.sender.repository.DeliveryLogRepository;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * Wires the listener container to a non-blocking, container-managed retry
 * policy: exponential backoff for up to 4 redeliveries, then the message is
 * published to a "&lt;topic&gt;.DLT" dead-letter topic and the matching
 * {@code DeliveryLog} is marked FAILED.
 */
@Configuration
public class KafkaConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, NotificationMessage> kafkaListenerContainerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory,
            DefaultErrorHandler errorHandler) {

        ConcurrentKafkaListenerContainerFactory<String, NotificationMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        // configurer.configure() is generically typed <Object, Object>; the boot-autoconfigured
        // ConsumerFactory is compatible at runtime, so a raw-type call is the standard way to
        // apply Boot's default listener container settings to a narrowly-typed factory.
        configurer.configure((ConcurrentKafkaListenerContainerFactory) factory,
                new DefaultKafkaConsumerFactory<>(consumerFactory.getConfigurationProperties()));
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafkaTemplate,
                                             DeliveryLogRepository deliveryLogRepository) {

        DeadLetterPublishingRecoverer dltRecoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition()));

        ConsumerRecordRecoverer recoverer = (record, ex) -> {
            dltRecoverer.accept(record, ex);
            markAsFailed(record, ex, deliveryLogRepository);
        };

        // 4 retries: 2s, 4s, 8s, 16s (capped at 20s), then routed to the DLT
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(4);
        backOff.setInitialInterval(2000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(20000L);

        return new DefaultErrorHandler(recoverer, backOff);
    }

    private void markAsFailed(org.apache.kafka.clients.consumer.ConsumerRecord<?, ?> record, Exception ex,
                               DeliveryLogRepository deliveryLogRepository) {
        if (!(record.value() instanceof NotificationMessage message)) {
            return;
        }
        Throwable rootCause = ex.getCause() != null ? ex.getCause() : ex;
        log.error("Notification id={} failed permanently after retries: {}", message.getId(), rootCause.getMessage());

        deliveryLogRepository.findByNotificationId(message.getId()).ifPresent(deliveryLog -> {
            deliveryLog.setStatus(DeliveryStatus.FAILED);
            deliveryLog.setErrorMessage(rootCause.getMessage());
            deliveryLogRepository.save(deliveryLog);
        });
    }
}
