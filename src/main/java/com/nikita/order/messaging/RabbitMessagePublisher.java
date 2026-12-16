package com.nikita.order.messaging;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.nikita.order.event.RabbitMessageEvent;

@Component
public class RabbitMessagePublisher {

    private static final Logger log =
            LoggerFactory.getLogger(RabbitMessagePublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitMessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(RabbitMessageEvent event) {
        try {
            MessageProperties properties = new MessageProperties();

            properties.setContentType(
                    MessageProperties.CONTENT_TYPE_TEXT_PLAIN);
            properties.setContentEncoding("UTF-8");
            properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);

            Message message = new Message(
                    event.payload().getBytes(StandardCharsets.UTF_8),
                    properties);

            CorrelationData correlation = new CorrelationData();

            rabbitTemplate.send(
                    event.exchange(),
                    event.routingKey(),
                    message,
                    correlation);

            CorrelationData.Confirm confirm =
                    correlation.getFuture().get(5, TimeUnit.SECONDS);

            if (!confirm.ack() || correlation.getReturned() != null) {
                throw new IllegalStateException(
                        "Pesan ditolak broker atau tidak memiliki tujuan queue");
            }

            log.info(
                    "Broker mengonfirmasi pesan dengan routing key {}",
                    event.routingKey());

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            log.error(
                    "Pengiriman {} terinterupsi; order sudah commit",
                    event.routingKey(), ex);

        } catch (Exception ex) {
            log.error(
                    "Pengiriman {} gagal atau tidak terkonfirmasi; "
                            + "order sudah commit dan pesan tidak disimpan untuk retry",
                    event.routingKey(), ex);
        }
    }
}