package com.pulsequeue.messaging;

import com.pulsequeue.order.OutboxEvent;
import com.pulsequeue.order.OutboxRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.annotation.Profile;

@Profile("!cloud")
@Component
public class OutboxPublisher {
    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(OutboxRepository repository,
                           KafkaTemplate<String, String> kafkaTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${pulsequeue.outbox.poll-interval-ms:500}")
    @Transactional
    public void publishPending() {
        for (OutboxEvent event : repository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                kafkaTemplate.send("orders", event.getAggregateId().toString(),
                    event.getPayload()).get();
                event.markPublished();
            } catch (Exception ex) {
                // Leave event unpublished. The next poll retries it.
                // Consumer processing must therefore be idempotent.
                break;
            }
        }
    }
}
