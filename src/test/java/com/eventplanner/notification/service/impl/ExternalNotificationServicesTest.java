package com.eventplanner.notification.service.impl;

import com.eventplanner.notification.dto.NotificationRequest;
import com.eventplanner.notification.dto.NotificationResult;
import com.eventplanner.notification.entity.Channel;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import org.springframework.http.HttpMethod;
import org.springframework.mail.MailSendException;

class ExternalNotificationServicesTest {

    @Test
    void smsSendsFormEncodedMessageAndRequiresProviderAcceptance() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://sms.test/send"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apiKey", "test-key"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("username=sandbox")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("to=%2B255712345678")))
                .andRespond(withSuccess("""
                        {"SMSMessageData":{"Recipients":[{"status":"Success"}]}}
                        """, MediaType.APPLICATION_JSON));
        SmsNotificationService service =
                new SmsNotificationService(builder, "https://sms.test/send", "sandbox", "test-key", "");

        NotificationResult result = service.send(request(Channel.SMS, null));

        assertTrue(result.isSent());
        server.verify();
    }

    @Test
    void smsReturnsFailureWhenProviderRejectsTheMessage() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://sms.test/send"))
                .andRespond(withSuccess("""
                        {"SMSMessageData":{"Recipients":[{"status":"InvalidPhoneNumber"}]}}
                        """, MediaType.APPLICATION_JSON));
        SmsNotificationService service =
                new SmsNotificationService(builder, "https://sms.test/send", "sandbox", "test-key", "");

        NotificationResult result = service.send(request(Channel.SMS, null));

        assertFalse(result.isSent());
        assertEquals("SMS provider did not accept the message", result.reason());
        server.verify();
    }

    @Test
    void whatsappUsesConfiguredTemplateAndBearerToken() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://graph.test/v21.0/123/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer wa-test-token"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("255712345678"))
                .andExpect(jsonPath("$.template.name").value("event_invitation"))
                .andExpect(jsonPath("$.template.components[0].parameters[2].text")
                        .value("https://example.test/rsvp/token"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        WhatsAppNotificationService service = new WhatsAppNotificationService(
                builder, "https://graph.test", "v21.0", "123", "wa-test-token",
                "event_invitation", "sw");

        NotificationResult result = service.send(request(Channel.WHATSAPP, null));

        assertTrue(result.isSent());
        server.verify();
    }

    @Test
    void whatsappProviderErrorsBecomeVisibleFailedResults() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://graph.test/v21.0/123/messages"))
                .andRespond(withServerError());
        WhatsAppNotificationService service = new WhatsAppNotificationService(
                builder, "https://graph.test", "v21.0", "123", "wa-test-token",
                "event_invitation", "sw");

        NotificationResult result = service.send(request(Channel.WHATSAPP, null));

        assertFalse(result.isSent());
        assertEquals("WhatsApp message could not be sent", result.reason());
        server.verify();
    }

    @Test
    void emailSendsMessageAndOptionalCalendarAttachment() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        EmailNotificationService service = new EmailNotificationService(mailSender, "from@example.test");

        NotificationResult result = service.send(request(Channel.EMAIL, "BEGIN:VCALENDAR".getBytes()));

        assertEquals(true, result.isSent());
        assertEquals("Invitation", message.getSubject());
        MimeMultipart parts = (MimeMultipart) message.getContent();
        assertEquals(2, parts.getCount());
        boolean calendarAttached = false;
        for (int i = 0; i < parts.getCount(); i++) {
            if ("event.ics".equals(parts.getBodyPart(i).getFileName())) {
                calendarAttached = parts.getBodyPart(i).getContentType().startsWith("text/calendar");
            }
        }
        assertTrue(calendarAttached, parts.getBodyPart(0).getFileName() + ":"
                + parts.getBodyPart(0).getContentType() + " | "
                + parts.getBodyPart(1).getFileName() + ":"
                + parts.getBodyPart(1).getContentType());
        verify(mailSender).send(message);
    }

    @Test
    void emailProviderFailureReturnsFailedResult() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenThrow(new MailSendException("SMTP unavailable"));
        EmailNotificationService service = new EmailNotificationService(mailSender, "from@example.test");

        NotificationResult result = service.send(request(Channel.EMAIL, null));

        assertFalse(result.isSent());
        assertEquals("Email could not be sent", result.reason());
    }

    private NotificationRequest request(Channel channel, byte[] attachment) {
        return new NotificationRequest(
                1L, 2L, channel, channel == Channel.EMAIL ? "guest@example.test" : "+255712345678",
                "Invitation", "You're invited", false, "Asha", "Wedding",
                "https://example.test/rsvp/token", attachment);
    }
}
