package com.shrinivas.healthcare_api_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.Map;
@Configuration
public class KafkaConfig {

    @Value("${app.kafka.topics.file-uploaded.name}")
    private String topicName;

    @Value("${app.kafka.topics.file-uploaded.partitions}")
    private Integer partitions;

    @Value("${app.kafka.topics.file-uploaded.replicas}")
    private Integer replicas;

    @Value("${app.kafka.topics.file-uploaded.min-insync-replicas}")
    private String minInsyncReplicas;

    @Bean
    public NewTopic fileUploadedTopic() {

        return TopicBuilder.name(topicName)
                .partitions(partitions)
                .replicas(replicas)
                .configs(Map.of(
                        "min.insync.replicas",
                        minInsyncReplicas
                ))
                .build();
    }
}