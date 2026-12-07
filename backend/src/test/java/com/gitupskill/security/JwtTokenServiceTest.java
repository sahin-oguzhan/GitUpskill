package com.gitupskill.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.common.validation.GitHubUsername;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {

    private SecurityProperties properties;
    private ObjectMapper objectMapper;
    private Instant fixedNow;

    @BeforeEach
    void setUp() {
        properties = new SecurityProperties();
        properties.getJwt().setSecret("unit-test-signing-key-with-more-than-32-bytes-length");
        properties.getJwt().setIssuer("gitupskill-auth");
        properties.getJwt().setAudience("gitupskill-api");
        properties.getJwt().setTtlSeconds(600);
        objectMapper = new ObjectMapper();
        fixedNow = Instant.parse("2026-11-29T12:00:00Z");
    }

    @Test
    void issuesAndVerifiesValidToken() {
        JwtTokenService service = new JwtTokenService(properties, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));
        JwtTokenService.IssuedToken issued = service.issueToken(
                "4242", GitHubUsername.parse("OctoCat"), "https://avatars.githubusercontent.com/u/4242");

        AuthenticatedUser verified = service.verifyToken(issued.token());

        assertThat(verified.subject()).isEqualTo("4242");
        assertThat(verified.githubUsername()).isEqualTo("OctoCat");
        assertThat(verified.avatarUrl()).isEqualTo("https://avatars.githubusercontent.com/u/4242");
        assertThat(verified.tokenId()).isEqualTo(issued.tokenId());
        assertThat(verified.expiresAt()).isEqualTo(fixedNow.plusSeconds(600));
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenService issuer = new JwtTokenService(properties, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));
        JwtTokenService.IssuedToken issued = issuer.issueToken("4242", GitHubUsername.parse("OctoCat"), null);

        JwtTokenService laterVerifier = new JwtTokenService(
                properties, objectMapper, Clock.fixed(fixedNow.plusSeconds(601), ZoneOffset.UTC));

        assertThatThrownBy(() -> laterVerifier.verifyToken(issued.token()))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);
    }

    @Test
    void rejectsRevokedToken() {
        JwtTokenService service = new JwtTokenService(properties, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));
        JwtTokenService.IssuedToken issued = service.issueToken("4242", GitHubUsername.parse("OctoCat"), null);

        service.revokeTokenId(issued.tokenId());

        assertThat(service.isRevoked(issued.tokenId())).isTrue();
        assertThatThrownBy(() -> service.verifyToken(issued.token()))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);
    }

    @Test
    void rejectsAlgNoneAndWrongAudienceOrIssuer() throws Exception {
        JwtTokenService service = new JwtTokenService(properties, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));

        // alg: none attack token
        String headerNone = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsBytes(Map.of("alg", "none", "typ", "JWT")));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsBytes(Map.of(
                        "iss", "gitupskill-auth",
                        "aud", "gitupskill-api",
                        "sub", "1",
                        "githubUsername", "octocat",
                        "jti", "abc",
                        "iat", fixedNow.getEpochSecond(),
                        "exp", fixedNow.plusSeconds(300).getEpochSecond())));
        String algNoneToken = headerNone + "." + payload + ".fakeSignature";

        assertThatThrownBy(() -> service.verifyToken(algNoneToken))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);

        // Wrong audience signed with same key
        SecurityProperties wrongAudProps = new SecurityProperties();
        wrongAudProps.getJwt().setSecret(properties.getJwt().getSecret());
        wrongAudProps.getJwt().setIssuer("gitupskill-auth");
        wrongAudProps.getJwt().setAudience("other-api");
        JwtTokenService wrongAudIssuer = new JwtTokenService(
                wrongAudProps, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));
        JwtTokenService.IssuedToken wrongAudToken = wrongAudIssuer.issueToken(
                "4242", GitHubUsername.parse("OctoCat"), null);

        assertThatThrownBy(() -> service.verifyToken(wrongAudToken.token()))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);
    }

    @Test
    void rejectsTamperedPayloadAndShortSecret() {
        JwtTokenService service = new JwtTokenService(properties, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC));
        JwtTokenService.IssuedToken issued = service.issueToken("4242", GitHubUsername.parse("OctoCat"), null);
        String[] parts = issued.token().split("\\.");
        String tamperedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"9999\"}".getBytes(StandardCharsets.UTF_8));
        String tamperedToken = parts[0] + "." + tamperedPayload + "." + parts[2];

        assertThatThrownBy(() -> service.verifyToken(tamperedToken))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);

        SecurityProperties weak = new SecurityProperties();
        weak.getJwt().setSecret("too-short");
        assertThatThrownBy(() -> new JwtTokenService(weak, objectMapper, Clock.fixed(fixedNow, ZoneOffset.UTC)))
                .isInstanceOf(IllegalStateException.class);
    }
}
