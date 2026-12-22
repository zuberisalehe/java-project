package com.eventplanner.config;

import com.eventplanner.auth.security.JwtAuthFilter;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token-bucket rate-limiting filter protecting public, auth, and RSVP endpoints
 * from brute-force and enumeration attacks per PRD non-functional requirements.
 *
 * <p>Rate: {@code app.rate-limit.requests-per-minute} (default 30) per IP.
 * Returns {@code 429 Too Many Requests} when the bucket is exhausted.</p>
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);

    private static final List<String> RATE_LIMITED_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/api/public/rsvp",
            "/login",
            "/forgot-password",
            "/reset-password",
            "/rsvp/"
    );

    private final Map<String, Bucket> ipBuckets = new ConcurrentHashMap<>();
    private final AppProperties appProperties;

    public RateLimitingFilter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();
        boolean shouldLimit = RATE_LIMITED_PATHS.stream().anyMatch(path::startsWith);

        if (!shouldLimit) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = resolveClientIp(request);
        Bucket bucket = ipBuckets.computeIfAbsent(ip, k -> newBucket());

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for IP={} path={}", ip, path);
            boolean isApiPath = path.startsWith("/api/");

            response.setStatus(429);
            response.setHeader("Retry-After", "60");

            if (isApiPath) {
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(
                    "{\"status\":429,\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests. Please try again later.\"}"
                );
            } else {
                response.setContentType(MediaType.TEXT_HTML_VALUE);
                response.sendRedirect(request.getContextPath() + "/login?rateLimited=true");
            }
        }
    }

    private Bucket newBucket() {
        int rpm = appProperties.getRateLimit().getRequestsPerMinute();
        Bandwidth limit = Bandwidth.builder()
                .capacity(rpm)
                .refillGreedy(rpm, Duration.ofMinutes(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return false; // evaluated per path inside doFilterInternal
    }
}
