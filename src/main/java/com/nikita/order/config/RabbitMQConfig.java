package com.nikita.order.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String ORDER_EXCHANGE = "order.events";
    public static final String QUERY_QUEUE = "order.query.queue";
    public static final String QUERY_FAILED_QUEUE = "order.query.failed";

    public static final String EMAIL_QUEUE = "order.email.queue";
    public static final String EMAIL_FAILED_QUEUE = "order.email.failed";

    @Bean
    public Declarables orderTopology() {
        TopicExchange exchange =
                new TopicExchange(ORDER_EXCHANGE, true, false);

        Queue queryQueue = QueueBuilder.durable(QUERY_QUEUE)
                .singleActiveConsumer()
                .deadLetterExchange("")
                .deadLetterRoutingKey(QUERY_FAILED_QUEUE)
                .build();

        Queue failedQueue =
                QueueBuilder.durable(QUERY_FAILED_QUEUE).build();

        Binding binding = BindingBuilder.bind(queryQueue)
                .to(exchange)
                .with("order.*");

        return new Declarables(
                exchange, queryQueue, failedQueue, binding);
    }

    @Bean
    public Declarables emailTopology() {
        Queue emailQueue = QueueBuilder.durable(EMAIL_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(EMAIL_FAILED_QUEUE)
                .build();

        Queue failedQueue =
                QueueBuilder.durable(EMAIL_FAILED_QUEUE).build();

        return new Declarables(emailQueue, failedQueue);
    }
}