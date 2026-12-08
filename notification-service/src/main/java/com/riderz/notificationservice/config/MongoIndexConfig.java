package com.riderz.notificationservice.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class MongoIndexConfig {

    @Bean
    public ApplicationRunner createNotificationIndexes(
            MongoTemplate mongoTemplate) {

        return args -> {

            // Unique index to prevent duplicate notifications.
            mongoTemplate.indexOps("notifications").createIndex(
                    new Index()
                            .on("idempotencyKey", Sort.Direction.ASC)
                            .unique()
                            .named("unique_notification_idempotency_key")
            );

            // Index to support notification claiming and scheduling.
            mongoTemplate.indexOps("notifications").createIndex(
                    new Index()
                            .on("status", Sort.Direction.ASC)
                            .on("nextAttemptAt", Sort.Direction.ASC)
                            .on("createdAt", Sort.Direction.ASC)
                            .named("notification_due_claim_index")
            );
        };
    }
}
