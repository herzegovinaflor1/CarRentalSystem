package com.rental.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private static final Map<String, String> TOPICS_BY_EVENT_TYPE = Map.of(
            "ReservationCreated", "car-rental.reservations",
            "CarAvailabilityChecked", "car-rental.availability-checks"
    );
    private static final String DEFAULT_TOPIC = "car-rental.events";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final Clock clock;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            KafkaEventPublisher kafkaEventPublisher,
            Clock clock
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaEventPublisher = kafkaEventPublisher;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.outbox.relay-interval-ms:300}")
    @Transactional
    public void relayPendingEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findByStatusOrderByIdAsc(OutboxEventStatus.PENDING);
        if (pending.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        for (OutboxEvent event : pending) {
            String topic = TOPICS_BY_EVENT_TYPE.getOrDefault(event.getEventType(), DEFAULT_TOPIC);
            kafkaEventPublisher.publish(topic, event.getAggregateId(), event.getPayload());
            event.markPublished(now);
        }
    }
}
