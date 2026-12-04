package com.rental.outbox;

public interface KafkaEventPublisher {

    void publish(String topic, String key, String payload);
}
