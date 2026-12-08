package com.riderz.userservice.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.riderz.userservice.event.UserNotificationPublisher;
import com.riderz.userservice.model.User;
import com.riderz.userservice.repository.UserRepository;

@Component
public class UserNotificationScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(UserNotificationScheduler.class);

    private final UserRepository userRepository;
    private final UserNotificationPublisher notificationPublisher;

    public UserNotificationScheduler(
            UserRepository userRepository,
            UserNotificationPublisher notificationPublisher) {

        this.userRepository = userRepository;
        this.notificationPublisher = notificationPublisher;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingWelcomeNotifications() {

        List<User> pendingUsers =
                userRepository.findByWelcomeNotificationPublishedFalse();

        for (User user : pendingUsers) {

            try {

                notificationPublisher.publishWelcomeNotification(user);

                user.setWelcomeNotificationPublished(true);
                userRepository.save(user);

                log.info(
                        "Welcome notification published for user {}",
                        user.getId()
                );

            } catch (Exception exception) {

                log.error(
                        "Welcome notification publication failed for user {}. "
                                + "It will be retried.",
                        user.getId(),
                        exception
                );
            }
        }
    }
}