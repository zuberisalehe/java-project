package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.service.NotificationService;
import jakarta.mail.MessagingException;
import jakarta.mail.BodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.util.ByteArrayDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "live")
public class EmailNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String from;

    public EmailNotificationService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(request.recipient());
            helper.setSubject(request.subject() == null ? "" : request.subject());
            helper.setText(request.body() == null ? "" : request.body(), request.html());
            request.attachment().ifPresent(attachment -> {
                try {
                    helper.addAttachment("event.ics",
                            new ByteArrayDataSource(attachment, "text/calendar; charset=UTF-8"));
                    for (int i = 0; i < helper.getRootMimeMultipart().getCount(); i++) {
                        BodyPart part = helper.getRootMimeMultipart().getBodyPart(i);
                        if ("event.ics".equals(part.getFileName())) {
                            part.setHeader("Content-Type", "text/calendar; charset=UTF-8; name=event.ics");
                            break;
                        }
                    }
                } catch (MessagingException ex) {
                    throw new AttachmentException(ex);
                }
            });
            mailSender.send(message);
            return NotificationResult.sent();
        } catch (MessagingException | MailException | AttachmentException ex) {
            log.warn("Email delivery failed: {}", ex.getClass().getSimpleName());
            return NotificationResult.failed("Email could not be sent");
        }
    }

    private static final class AttachmentException extends RuntimeException {
        private AttachmentException(MessagingException cause) {
            super(cause);
        }
    }
}
