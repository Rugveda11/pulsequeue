package com.pulsequeue.messaging;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;
import com.pulsequeue.order.OrderEntity;
import com.pulsequeue.order.OrderRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;

@Profile("!cloud")
@Component
public class OrderConsumer {
    private final OrderRepository orders;
    private final ObjectMapper mapper;

    public OrderConsumer(OrderRepository orders, ObjectMapper mapper) {
        this.orders = orders;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "orders", groupId = "pulsequeue-order-workers")
    @Transactional
    public void consume(String payload) throws Exception {
        JsonNode event = mapper.readTree(payload);
        UUID orderId = UUID.fromString(event.get("orderId").asText());

        OrderEntity order = orders.findById(orderId)
            .orElseThrow(() -> new IllegalStateException("Order missing: " + orderId));

        if (order.getStatus() == com.pulsequeue.order.OrderStatus.COMPLETED) {
            return; // Idempotent consumer: duplicate event is harmless.
        }

        order.markProcessing();
        // TODO: Replace this simulated work with actual business processing.
        Thread.sleep(25);
        order.markCompleted();
    }
}
