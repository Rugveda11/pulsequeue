package com.pulsequeue.order;

import tools.jackson.databind.ObjectMapper;
import com.pulsequeue.api.CreateOrderRequest;
import com.pulsequeue.api.OrderResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {
    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);

    private final OrderRepository orders;
    private final OutboxRepository outbox;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orders, OutboxRepository outbox,
                        StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.orders = orders;
        this.outbox = outbox;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, String idempotencyKey) {
        String redisKey = "pulsequeue:idempotency:" + idempotencyKey;
        String existingId = redis.opsForValue().get(redisKey);
        if (existingId != null) {
            return orders.findById(UUID.fromString(existingId))
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalStateException(
                    "Idempotency record exists but order is missing; retry shortly"));
        }

        UUID id = UUID.randomUUID();
        Boolean claimed = redis.opsForValue()
            .setIfAbsent(redisKey, id.toString(), IDEMPOTENCY_TTL);

        if (!Boolean.TRUE.equals(claimed)) {
            String racedId = redis.opsForValue().get(redisKey);
            if (racedId == null) {
                throw new IllegalStateException("Could not claim idempotency key; retry request");
            }
            return orders.findById(UUID.fromString(racedId))
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalStateException(
                    "Request is being created; retry shortly"));
        }

        try {
            OrderEntity order = new OrderEntity(id, request.customerId(), request.amount());
            orders.save(order);

            String payload = objectMapper.writeValueAsString(
                Map.of("eventId", UUID.randomUUID(), "orderId", id,
                       "customerId", request.customerId(), "amount", request.amount())
            );
            outbox.save(new OutboxEvent(id, "OrderSubmitted", payload));
            return toResponse(order);
        } catch ( RuntimeException ex) {
            redis.delete(redisKey);
            throw new IllegalStateException("Unable to create order", ex);
        }
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID id) {
        return orders.findById(id).map(this::toResponse)
            .orElseThrow(() -> new OrderNotFoundException(id));
    }

    private OrderResponse toResponse(OrderEntity order) {
        return new OrderResponse(order.getId(), order.getStatus(), order.getCreatedAt());
    }
}
