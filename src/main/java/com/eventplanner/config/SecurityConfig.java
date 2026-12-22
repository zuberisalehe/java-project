package com.eventplanner.config;

import com.eventplanner.auth.security.CustomUserDetailsService;
import com.eventplanner.auth.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter;

/**
 * Dual Spring Security filter chain configuration per PRD AUTH requirements.
 *
 * <ul>
 *   <li><strong>Chain 1 ({@code @Order(1)})</strong>: {@code /api/**} — stateless JWT,
 *       CSRF disabled, returns JSON 401/403.</li>
 *   <li><strong>Chain 2 ({@code @Order(2)})</strong>: All other routes — stateful session,
 *       CSRF enabled on all forms including logout, Thymeleaf views.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          JwtAuthFilter jwtAuthFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthFilter = jwtAuthFilter;
    }

    // ─── Password encoder ─────────────────────────────────────────────────────

    /**
     * BCrypt password encoder with strength ≥ 10 as required by the PRD.
     *
     * @return configured {@link BCryptPasswordEncoder}
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // ─── Authentication ───────────────────────────────────────────────────────

    /**
     * DAO authentication provider wired to the custom user details service.
     *
     * @return configured {@link AuthenticationProvider}
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * Exposes the {@link AuthenticationManager} for use in the API auth controller.
     *
     * @param config Spring's authentication configuration
     * @return authentication manager
     * @throws Exception on configuration error
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    // ─── Chain 1: Stateless REST API /api/** ──────────────────────────────────

    /**
     * Stateless JWT filter chain for {@code /api/**}.
     * CSRF is disabled for this chain only (no browser cookie state).
     *
     * @param http Spring HTTP security builder
     * @return configured stateless {@link SecurityFilterChain}
     * @throws Exception on configuration error
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/auth/register",
                    "/api/auth/login",
                    "/api/auth/forgot-password",
                    "/api/auth/reset-password",
                    "/api/public/**"
                ).permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().hasAnyRole("USER", "ADMIN")
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setContentType("application/json;charset=UTF-8");
                    res.setStatus(401);
                    res.getWriter().write(
                        "{\"status\":401,\"code\":\"UNAUTHENTICATED\",\"message\":\"Authentication required\"}"
                    );
                })
                .accessDeniedHandler((req, res, e) -> {
                    res.setContentType("application/json;charset=UTF-8");
                    res.setStatus(403);
                    res.getWriter().write(
                        "{\"status\":403,\"code\":\"FORBIDDEN\",\"message\":\"Access denied\"}"
                    );
                })
            );

        return http.build();
    }

    // ─── Chain 2: Stateful session / Thymeleaf web ────────────────────────────

    /**
     * Stateful session-based filter chain for Thymeleaf web routes.
     * CSRF is enabled on all forms. Security headers follow OWASP recommendations.
     *
     * @param http Spring HTTP security builder
     * @return configured stateful {@link SecurityFilterChain}
     * @throws Exception on configuration error
     */
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/login", "/register", "/forgot-password", "/reset-password",
                    "/rsvp/**", "/error",
                    "/css/**", "/js/**", "/img/**", "/webjars/**",
                    "/actuator/health"
                ).permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().hasAnyRole("USER", "ADMIN")
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .authenticationProvider(authenticationProvider())
            .headers(headers -> headers
                .httpStrictTransportSecurity(hsts -> hsts
                    .maxAgeInSeconds(31536000)
                    .includeSubDomains(true))
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(cto -> {})
                .xssProtection(xss ->
                    xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK))
            )
            .sessionManagement(session -> session
                .sessionFixation().migrateSession()
                .maximumSessions(5)
            );

        return http.build();
    }
}
