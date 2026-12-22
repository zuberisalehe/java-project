package com.eventplanner.notification.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@ConditionalOnProperty(name = "app.notifications.mode", havingValue = "live")
public class SmsNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationService.class);

    private final RestClient client;
    private final String username;
    private final String apiKey;
    private final String senderId;

    public SmsNotificationService(
            RestClient.Builder builder,
            @Value("${sms.at.base-url}") String url,
            @Value("${sms.at.username}") String username,
            @Value("${sms.at.api-key:}") String apiKey,
            @Value("${sms.at.sender-id:}") String senderId) {
        this.client = builder.baseUrl(url).build();
        this.username = username;
        this.apiKey = apiKey;
        this.senderId = senderId;
    }

    @Override
    public Channel channel() {
        return Channel.SMS;
    }

    @Override
    public NotificationResult send(NotificationRequest request) {
        if (apiKey.isBlank()) {
            return NotificationResult.failed("SMS provider is not configured");
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("username", username);
            form.add("to", request.recipient());
            form.add("message", request.body());
            if (!senderId.isBlank()) {
                form.add("from", senderId);
            }

            JsonNode response = client.post()
                    .header("apiKey", apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode recipients = response == null
                    ? null
                    : response.path("SMSMessageData").path("Recipients");
            if (recipients != null && recipients.isArray()) {
                for (JsonNode recipient : recipients) {
                    String status = recipient.path("status").asText();
                    if ("Success".equalsIgnoreCase(status) || "Sent".equalsIgnoreCase(status)) {
                        return NotificationResult.sent();
                    }
                }
            }
            log.warn("SMS provider did not accept a message");
            return NotificationResult.failed("SMS provider did not accept the message");
        } catch (RestClientException ex) {
            log.warn("SMS provider request failed: {}", ex.getClass().getSimpleName());
            return NotificationResult.failed("SMS provider is unavailable");
        }
    }
}
