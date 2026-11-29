package com.shrinivas.healthcare_api_service.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class OutboxKafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OutboxKafkaProducerService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, Object>> publish(
            String topic,
            String key,
            Map<String, Object> payload) {

        return kafkaTemplate.send(topic, key, payload);
    }
}
