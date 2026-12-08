package com.riderz.paymentservice.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.riderz.paymentservice.messaging.PaymentNotificationPublisher;
import com.riderz.paymentservice.model.Payment;
import com.riderz.paymentservice.repository.PaymentRepository;

@Component
public class PaymentNotificationScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentNotificationScheduler.class);

    private final PaymentRepository paymentRepository;
    private final PaymentNotificationPublisher notificationPublisher;
    private final MongoTemplate mongoTemplate;

    public PaymentNotificationScheduler(
            PaymentRepository paymentRepository,
            PaymentNotificationPublisher notificationPublisher,
            MongoTemplate mongoTemplate) {

        this.paymentRepository = paymentRepository;
        this.notificationPublisher = notificationPublisher;
        this.mongoTemplate = mongoTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingPaymentNotifications() {

        List<Payment> payments =
                paymentRepository.findByNotificationPublishedFalse();

        for (Payment payment : payments) {

            try {

                notificationPublisher.publishPaymentUpdate(payment);

                Query query = new Query(
                        new Criteria().andOperator(
                                Criteria.where("_id").is(payment.getId()),
                                Criteria.where("status").is(payment.getStatus()),
                                Criteria.where("notificationPublished").is(false)
                        )
                );

                mongoTemplate.updateFirst(
                        query,
                        new Update().set("notificationPublished", true),
                        Payment.class
                );

                log.info(
                        "Payment notification published. Payment ID: {}, Status: {}",
                        payment.getId(),
                        payment.getStatus());

            } catch (Exception exception) {

                log.error(
                        "Could not publish notification for payment {}. "
                                + "It will be retried.",
                        payment.getId(),
                        exception);
            }
        }
    }
}