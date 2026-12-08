package com.riderz.notificationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.riderz.notificationservice.model.Notification;
import com.riderz.notificationservice.model.NotificationStatus;

import com.mongodb.client.result.UpdateResult;

@Service
public class NotificationClaimService {

    private static final int MAX_ATTEMPTS = 8;
    private static final int LEASE_MINUTES = 5;

    private final MongoTemplate mongoTemplate;

    public NotificationClaimService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public Notification claimNextDueNotification() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime leaseExpiry = now.minusMinutes(LEASE_MINUTES);

        Criteria dueNotification = new Criteria().andOperator(
                Criteria.where("status").in(
                        List.of(
                                NotificationStatus.PENDING,
                                NotificationStatus.FAILED
                        )
                ),
                Criteria.where("nextAttemptAt").lte(now)
        );

        Criteria expiredClaim = new Criteria().andOperator(
                Criteria.where("status")
                        .is(NotificationStatus.PROCESSING),
                Criteria.where("claimedAt").lte(leaseExpiry)
        );

        Query query = new Query();

        query.addCriteria(
                new Criteria().andOperator(
                        Criteria.where("attempts").lt(MAX_ATTEMPTS),
                        new Criteria().orOperator(
                                dueNotification,
                                expiredClaim
                        )
                )
        );

        query.with(
                Sort.by(Sort.Direction.ASC, "createdAt")
        );

        String claimToken = UUID.randomUUID().toString();

        Update update = new Update()
                .set("status", NotificationStatus.PROCESSING)
                .set("claimedAt", now)
                .set("claimToken", claimToken)
                .inc("attempts", 1);

        return mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Notification.class
        );
    }

    public boolean markAsSent(
            String notificationId,
            String claimToken) {

        Query query = ownedClaimQuery(notificationId, claimToken);

        Update update = new Update()
                .set("status", NotificationStatus.SENT)
                .set("sentAt", LocalDateTime.now())
                .set("nextAttemptAt", null)
                .set("claimedAt", null)
                .set("claimToken", null)
                .set("lastError", null);

        UpdateResult result = mongoTemplate.updateFirst(
                query,
                update,
                Notification.class
        );

        return result.getModifiedCount() == 1;
    }

    public boolean markAsFailed(
            String notificationId,
            String claimToken,
            int attempts,
            String errorMessage) {

        Query query = ownedClaimQuery(notificationId, claimToken);

        Update update = new Update()
                .set("status", NotificationStatus.FAILED)
                .set("claimedAt", null)
                .set("claimToken", null)
                .set("lastError", errorMessage);

        if (attempts >= MAX_ATTEMPTS) {

            update.set("nextAttemptAt", null);

        } else {

            long delayMinutes = Math.min(
                    1L << (attempts - 1),
                    30L
            );

            update.set(
                    "nextAttemptAt",
                    LocalDateTime.now().plusMinutes(delayMinutes)
            );
        }

        UpdateResult result = mongoTemplate.updateFirst(
                query,
                update,
                Notification.class
        );

        return result.getModifiedCount() == 1;
    }

    private Query ownedClaimQuery(
            String notificationId,
            String claimToken) {

        Query query = new Query();

        query.addCriteria(
                Criteria.where("_id").is(notificationId)
                        .and("status").is(NotificationStatus.PROCESSING)
                        .and("claimToken").is(claimToken)
        );

        return query;
    }
}
