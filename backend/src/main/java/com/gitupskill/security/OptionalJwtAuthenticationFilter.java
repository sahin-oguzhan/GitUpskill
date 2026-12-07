package com.gitupskill.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.web.CorrelationIdFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Authenticates optional JWT tokens before rate limiting runs.
 * - No credentials -> proceeds as anonymous (zero-login public flow).
 * - Explicit Authorization: Bearer header with invalid/expired/revoked token -> generic 401.
 * - Expired/invalid HttpOnly session cookie -> cleared cleanly and treated as anonymous on public routes.
 */
public class OptionalJwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Pattern BEARER_PATTERN =
            Pattern.compile("^Bearer ([A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+)$", Pattern.CASE_INSENSITIVE);

    private final JwtTokenService jwtTokenService;
    private final SecurityProperties properties;
    private final ObjectMapper objectMapper;

    public OptionalJwtAuthenticationFilter(
            JwtTokenService jwtTokenService,
            SecurityProperties properties,
            ObjectMapper objectMapper) {
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && !authHeader.isBlank()) {
            String bearerToken = extractBearerToken(authHeader);
            if (bearerToken == null) {
                writeUnauthorized(request, response);
                return;
            }
            try {
                AuthenticatedUser user = jwtTokenService.verifyToken(bearerToken);
                setSecurityContext(user);
            } catch (JwtTokenService.InvalidTokenException ex) {
                writeUnauthorized(request, response);
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }

        String cookieToken = extractSessionCookie(request);
        if (cookieToken != null && !cookieToken.isBlank()) {
            try {
                AuthenticatedUser user = jwtTokenService.verifyToken(cookieToken);
                setSecurityContext(user);
            } catch (JwtTokenService.InvalidTokenException ex) {
                clearSessionCookie(response);
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearerToken(String header) {
        if (header.length() > JwtTokenService.MAX_BEARER_HEADER_LENGTH) {
            return null;
        }
        Matcher matcher = BEARER_PATTERN.matcher(header);
        return matcher.matches() ? matcher.group(1) : null;
    }

    private String extractSessionCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String cookieName = properties.getJwt().getCookieName();
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void setSecurityContext(AuthenticatedUser user) {
        var auth = new UsernamePasswordAuthenticationToken(
                user,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_GITHUB_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearSessionCookie(HttpServletResponse response) {
        ResponseCookie expired = ResponseCookie.from(properties.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired credentials.");
        problem.setTitle("Unauthorized");
        Object correlationId = request.getAttribute(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId.toString());
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
