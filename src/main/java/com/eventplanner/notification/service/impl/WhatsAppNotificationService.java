package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import com.eventplanner.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "live")
public class WhatsAppNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppNotificationService.class);

    private final RestClient client;
    private final String apiVersion;
    private final String phoneNumberId;
    private final String token;
    private final String templateName;
    private final String templateLanguage;

    public WhatsAppNotificationService(
            RestClient.Builder builder,
            @Value("${whatsapp.api-url}") String apiUrl,
            @Value("${whatsapp.api-version}") String apiVersion,
            @Value("${whatsapp.phone-number-id:}") String phoneNumberId,
            @Value("${whatsapp.token:}") String token,
            @Value("${whatsapp.template-name:event_invitation}") String templateName,
            @Value("${whatsapp.template-lang:sw}") String templateLanguage) {
        this.client = builder.baseUrl(apiUrl).build();
        this.apiVersion = apiVersion;
        this.phoneNumberId = phoneNumberId;
        this.token = token;
        this.templateName = templateName;
        this.templateLanguage = templateLanguage;
    }

    @Override
    public Channel channel() {
        return Channel.WHATSAPP;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        if (phoneNumberId.isBlank() || token.isBlank()) {
            return NotificationResult.failed("WhatsApp provider is not configured");
        }
        Map<String, Object> template = Map.of(
                "name", templateName,
                "language", Map.of("code", templateLanguage),
                "components", List.of(Map.of(
                        "type", "body",
                        "parameters", List.of(
                                textParameter(request.guestName()),
                                textParameter(request.eventTitle()),
                                textParameter(request.rsvpUrl())
                        )
                ))
        );
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "to", request.recipient().replace("+", ""),
                "type", "template",
                "template", template
        );
        try {
            client.post()
                    .uri("/{version}/{phoneNumberId}/messages", apiVersion, phoneNumberId)
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            return NotificationResult.sent();
        } catch (RestClientException ex) {
            log.warn("WhatsApp provider request failed: {}", ex.getClass().getSimpleName());
            return NotificationResult.failed("WhatsApp message could not be sent");
        }
    }

    private Map<String, Object> textParameter(String text) {
        return Map.of("type", "text", "text", text == null ? "" : text);
    }
}
