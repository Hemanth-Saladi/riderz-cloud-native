package com.riderz.paymentservice.messaging;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.riderz.paymentservice.config.PaymentRabbitMQConfig;
import com.riderz.paymentservice.dto.NotificationEvent;
import com.riderz.paymentservice.model.Payment;

@Component
public class PaymentNotificationPublisher {

    private static final String ROUTING_KEY = "payment.updated";

    private final RabbitTemplate rabbitTemplate;

    public PaymentNotificationPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPaymentUpdate(Payment payment) {

        if (payment.getRecipientEmail() == null
                || payment.getRecipientEmail().isBlank()) {

            throw new IllegalStateException(
                    "Recipient email is missing for payment "
                            + payment.getId());
        }

        NotificationEvent event = new NotificationEvent(
                "payment:" + payment.getId() + ":"
                        + payment.getStatus().name(),
                ROUTING_KEY,
                payment.getRecipientEmail(),
                payment.getRecipientName(),
                payment.getPassengerId(),
                payment.getBookingId(),
                null,
                payment.getId(),
                null,
                null,
                null,
                null,
                null,
                payment.getCurrency(),
                payment.getPaymentMethod() == null
                        ? null
                        : payment.getPaymentMethod().name(),
                payment.getStatus().name(),
                payment.getAmount(),
                payment.getPaymentReference(),
                payment.getProcessedAt() == null
                        ? LocalDateTime.now()
                        : payment.getProcessedAt()
        );

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        try {

            rabbitTemplate.convertAndSend(
                    PaymentRabbitMQConfig.NOTIFICATION_EXCHANGE,
                    ROUTING_KEY,
                    event,
                    correlationData
            );

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(
                            5,
                            TimeUnit.SECONDS);

            if (!confirm.ack()) {
                throw new IllegalStateException(
                        "RabbitMQ rejected payment notification: "
                                + confirm.reason());
            }

            if (correlationData.getReturned() != null) {
                throw new IllegalStateException(
                        "Payment notification was returned by RabbitMQ");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while publishing payment notification",
                    exception);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not publish payment notification for payment "
                            + payment.getId(),
                    exception);
        }
    }
}