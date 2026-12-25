package com.queueflow.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Configurable email provider: sends via SMTP when explicitly enabled and configured;
 * otherwise logs the message cleanly without causing startup failures.
 */
@Component
public class ConfigurableEmailProvider implements EmailProvider {

    private static final Logger log = LoggerFactory.getLogger(ConfigurableEmailProvider.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String smtpHost;
    private final String fromAddress;

    public ConfigurableEmailProvider(
        ObjectProvider<JavaMailSender> mailSenderProvider,
        @Value("${app.notifications.email.enabled:false}") boolean mailEnabled,
        @Value("${spring.mail.host:}") String smtpHost,
        @Value("${app.notifications.email.from:no-reply@queueflow.local}") String fromAddress
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.smtpHost = smtpHost;
        this.fromAddress = fromAddress;
    }

    @Override
    public boolean send(String to, String subject, String body) {
        if (mailEnabled && mailSender != null && smtpHost != null && !smtpHost.isBlank()) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(fromAddress);
                msg.setTo(to);
                msg.setSubject(subject);
                msg.setText(body);
                mailSender.send(msg);
                log.info("Email notification sent via SMTP to {} [{}]", to, subject);
                return true;
            } catch (Exception ex) {
                log.warn("SMTP delivery failed for {} [{}]: {}", to, subject, ex.getMessage());
                return false;
            }
        }
        log.info("EMAIL_LOG_FALLBACK to={} subject=\"{}\" body=\"{}\"", to, subject, body);
        return false;
    }

    @Override
    public String providerName() {
        return (mailEnabled && mailSender != null && smtpHost != null && !smtpHost.isBlank())
            ? "SMTP"
            : "LOG_FALLBACK";
    }
}
