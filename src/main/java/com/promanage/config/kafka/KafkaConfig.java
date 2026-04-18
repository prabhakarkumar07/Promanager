package com.promanage.config.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;

@Configuration
public class KafkaConfig {

    public static final String TOPIC_ISSUE_EVENTS       = "issue-events";
    public static final String TOPIC_COMMENT_EVENTS     = "comment-events";
    public static final String TOPIC_NOTIFICATION_SEND  = "notification-send";
    public static final String TOPIC_AUDIT_EVENTS       = "audit-events";
    public static final String TOPIC_EMAIL_SEND         = "email-send";

    @Bean
    public NewTopic issueEventsTopic() {
        return TopicBuilder.name(TOPIC_ISSUE_EVENTS).partitions(6).replicas(1).build();
    }

    @Bean
    public NewTopic commentEventsTopic() {
        return TopicBuilder.name(TOPIC_COMMENT_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic notificationSendTopic() {
        return TopicBuilder.name(TOPIC_NOTIFICATION_SEND).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic auditEventsTopic() {
        return TopicBuilder.name(TOPIC_AUDIT_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic emailSendTopic() {
        return TopicBuilder.name(TOPIC_EMAIL_SEND).partitions(3).replicas(1).build();
    }

    // ✅ CLEAN FACTORY (NO CONVERTER)
    @Bean
    public ConcurrentKafkaListenerContainerFactory<Object, Object> kafkaListenerContainerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory) {

        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        configurer.configure(factory, consumerFactory);

        return factory;
    }
}