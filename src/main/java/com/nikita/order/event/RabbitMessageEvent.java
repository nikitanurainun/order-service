package com.nikita.order.event;

public record RabbitMessageEvent(
        String exchange,
        String routingKey,
        String payload
) {
}