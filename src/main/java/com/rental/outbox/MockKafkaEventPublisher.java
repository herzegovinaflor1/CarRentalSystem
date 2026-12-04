package com.rental.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MockKafkaEventPublisher implements KafkaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MockKafkaEventPublisher.class);

    @Override
    public void publish(String topic, String key, String payload) {
        log.info("[MOCK KAFKA] would publish to topic=\"{}\" key=\"{}\" payload={}", topic, key, payload);
    }
}
