
package com.riderz.notificationservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@EnabledIfSystemProperty(
        named = "riderz.email.integration",
        matches = "true"
)
class GmailSmtpIntegrationTest {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String senderEmail;

    @Test
    void shouldSendTestEmailThroughGmail() {

        assertFalse(
                senderEmail == null || senderEmail.isBlank(),
                "MAIL_USERNAME is not configured."
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo("hemanthsaladi2004@gmail.com");
        message.setSubject("Riderz - Email Integration Test");
        message.setText("""
                Hello!

                This is a test email from the Riderz Notification Service.

                Gmail SMTP integration is working correctly.

                This is an automated test message.
                """);

        mailSender.send(message);
    }
}
