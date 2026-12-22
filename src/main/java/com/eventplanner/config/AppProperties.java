package com.eventplanner.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Centralized application configuration properties bound from {@code app.*}.
 * Acts as a Spring-managed singleton configuration source across all modules.
 */
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrl = "http://localhost:8080";
    private String timeZone = "Africa/Dar_es_Salaam";
    private String currency = "TZS";

    private Notifications notifications = new Notifications();
    private Mail mail = new Mail();
    private Jwt jwt = new Jwt();
    private RateLimit rateLimit = new RateLimit();
    private Calendar calendar = new Calendar();

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getTimeZone() { return timeZone; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Notifications getNotifications() { return notifications; }
    public void setNotifications(Notifications notifications) { this.notifications = notifications; }

    public Mail getMail() { return mail; }
    public void setMail(Mail mail) { this.mail = mail; }

    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }

    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

    public Calendar getCalendar() { return calendar; }
    public void setCalendar(Calendar calendar) { this.calendar = calendar; }

    /** Notification operational settings. */
    public static class Notifications {
        private String mode = "mock";

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
    }

    /** Outbound mail sender settings. */
    public static class Mail {
        private String from = "no-reply@eventplanner.example.com";

        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }
    }

    /** JWT signing and expiration settings. */
    public static class Jwt {
        private String secret;
        private long expirationSeconds = 3600L;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }

        public long getExpirationSeconds() { return expirationSeconds; }
        public void setExpirationSeconds(long expirationSeconds) { this.expirationSeconds = expirationSeconds; }
    }

    /** Rate limiting configuration for public and auth endpoints. */
    public static class RateLimit {
        private int requestsPerMinute = 30;

        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
    }

    /** Calendar integration settings. */
    public static class Calendar {
        private Google google = new Google();

        public Google getGoogle() { return google; }
        public void setGoogle(Google google) { this.google = google; }

        /** Google Calendar toggle settings. */
        public static class Google {
            private boolean enabled = false;
            private String apiUrl = "https://www.googleapis.com/calendar/v3";

            public boolean isEnabled() { return enabled; }
            public void setEnabled(boolean enabled) { this.enabled = enabled; }

            public String getApiUrl() { return apiUrl; }
            public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
        }
    }
}
