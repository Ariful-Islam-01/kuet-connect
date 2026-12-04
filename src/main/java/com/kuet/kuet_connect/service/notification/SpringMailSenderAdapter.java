package com.kuet.kuet_connect.service.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Adapter pattern: adapts Spring's JavaMailSender to the application's EmailPort interface,
 * with safe fallback when SMTP is disabled or unconfigured.
 */
@Component
public class SpringMailSenderAdapter implements EmailPort {

    private static final Logger log = LoggerFactory.getLogger(SpringMailSenderAdapter.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean emailEnabled;
    private final String fromAddress;

    public SpringMailSenderAdapter(ObjectProvider<JavaMailSender> mailSenderProvider,
                                   @Value("${app.notification.email.enabled:false}") boolean emailEnabled,
                                   @Value("${app.notification.email.from:noreply@kuet-connect.local}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.emailEnabled = emailEnabled;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!emailEnabled || mailSender == null) {
            log.info("Email notification skipped (emailEnabled={}, mailSenderPresent={}) -> to={}, subject={}",
                    emailEnabled, mailSender != null, to, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject("[KUET Connect] " + subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("Failed to send email notification to {}: {}", to, ex.getMessage());
        }
    }
}
