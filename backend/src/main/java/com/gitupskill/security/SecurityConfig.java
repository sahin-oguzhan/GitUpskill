package com.gitupskill.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.web.CorrelationIdFilter;
import com.gitupskill.common.web.RequestBodySizeLimitFilter;
import com.gitupskill.events.KafkaEventProperties;
import com.gitupskill.scanner.ScannerProperties;
import com.gitupskill.security.ratelimit.RateLimitService;
import com.gitupskill.security.ratelimit.RateLimitingFilter;
import com.gitupskill.storage.S3StorageProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Clock;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({
        SecurityProperties.class,
        ScannerProperties.class,
        KafkaEventProperties.class,
        S3StorageProperties.class
})
public class SecurityConfig {

    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    UserDetailsService disabledPasswordUserDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Password-based authentication is disabled.");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityProperties properties,
            JwtTokenService jwtTokenService,
            RateLimitService rateLimitService,
            ObjectMapper objectMapper) throws Exception {

        var correlationIdFilter = new CorrelationIdFilter();
        var bodySizeLimitFilter = new RequestBodySizeLimitFilter(properties.getMaxRequestBodyBytes(), objectMapper);
        var optionalJwtFilter = new OptionalJwtAuthenticationFilter(jwtTokenService, properties, objectMapper);
        var rateLimitingFilter = new RateLimitingFilter(rateLimitService, objectMapper);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource(properties)))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .headers(headers -> {
                    headers.contentTypeOptions(cto -> {});
                    headers.frameOptions(fo -> fo.deny());
                    headers.referrerPolicy(rp -> rp.policy(
                            ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN));
                    headers.permissionsPolicyHeader(pp -> pp.policy("camera=(), microphone=(), geolocation=()"));
                    if (properties.isHstsEnabled()) {
                        headers.httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31_536_000));
                    } else {
                        headers.httpStrictTransportSecurity(hsts -> hsts.disable());
                    }
                })
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public zero-login primary flow + optional GitHub OAuth endpoints
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/public/**").permitAll()
                        .requestMatchers("/api/v1/scans/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/storage/cards/*/*/presign-download").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/storage/cards/presign-upload").authenticated()
                        .anyRequest().denyAll()
                )
                .addFilterBefore(correlationIdFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(bodySizeLimitFilter, CorrelationIdFilter.class)
                .addFilterAfter(optionalJwtFilter, RequestBodySizeLimitFilter.class)
                .addFilterAfter(rateLimitingFilter, OptionalJwtAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.getCors().getAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-Id"));
        config.setExposedHeaders(List.of(
                "X-Correlation-Id",
                "X-RateLimit-Limit",
                "X-RateLimit-Remaining",
                "X-RateLimit-Reset",
                "Retry-After"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
