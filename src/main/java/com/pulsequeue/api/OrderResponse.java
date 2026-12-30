package com.pulsequeue.api;

import com.pulsequeue.order.OrderStatus;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(UUID orderId, OrderStatus status, Instant createdAt) {}
