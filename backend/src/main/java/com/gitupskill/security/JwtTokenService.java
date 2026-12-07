package com.gitupskill.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gitupskill.common.validation.GitHubUsername;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * First-party HMAC-SHA256 JWT service enforcing a fixed HS256 algorithm,
 * exact issuer/audience verification, constant-time MAC validation, and jti revocation.
 */
@Service
public class JwtTokenService {

    public static final int MAX_BEARER_HEADER_LENGTH = 8192;

    private static final String FIXED_ALG = "HS256";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Pattern JWT_FORMAT = Pattern.compile("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$");
    private static final Base64.Encoder B64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_URL_DECODER = Base64.getUrlDecoder();

    private final SecurityProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final byte[] signingKeyBytes;
    private final Cache<String, Instant> revokedTokenIds;

    public JwtTokenService(SecurityProperties properties, ObjectMapper objectMapper, Clock clock) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.signingKeyBytes = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (this.signingKeyBytes.length < 32) {
            throw new IllegalStateException("JWT signing secret must be at least 32 UTF-8 bytes.");
        }
        this.revokedTokenIds = Caffeine.newBuilder()
                .maximumSize(100_000)
                .expireAfterWrite(Duration.ofSeconds(Math.max(properties.getJwt().getTtlSeconds(), 300)))
                .build();
    }

    public IssuedToken issueToken(String subject, GitHubUsername githubUsername, String avatarUrl) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("Subject must not be blank.");
        }
        Instant now = clock.instant();
        long iat = now.getEpochSecond();
        long exp = iat + properties.getJwt().getTtlSeconds();
        String jti = UUID.randomUUID().toString();

        Map<String, Object> header = Map.of("alg", FIXED_ALG, "typ", "JWT");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("iss", properties.getJwt().getIssuer());
        payload.put("aud", properties.getJwt().getAudience());
        payload.put("sub", subject);
        payload.put("githubUsername", githubUsername.value());
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            payload.put("avatarUrl", avatarUrl);
        }
        payload.put("jti", jti);
        payload.put("iat", iat);
        payload.put("exp", exp);

        try {
            String headerB64 = B64_URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
            String payloadB64 = B64_URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerB64 + "." + payloadB64;
            byte[] signature = computeHmac(signingInput);
            String signatureB64 = B64_URL_ENCODER.encodeToString(signature);
            return new IssuedToken(signingInput + "." + signatureB64, jti, Instant.ofEpochSecond(exp));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign session token.", ex);
        }
    }

    public AuthenticatedUser verifyToken(String token) {
        if (token == null || token.length() > MAX_BEARER_HEADER_LENGTH || !JWT_FORMAT.matcher(token).matches()) {
            throw new InvalidTokenException("Invalid token format.");
        }

        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new InvalidTokenException("Invalid token structure.");
        }

        // Verify signature FIRST before trusting any decoded claims.
        String signingInput = parts[0] + "." + parts[1];
        byte[] providedSignature;
        try {
            providedSignature = B64_URL_DECODER.decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new InvalidTokenException("Malformed signature.");
        }

        byte[] expectedSignature = computeHmac(signingInput);
        if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
            throw new InvalidTokenException("Signature verification failed.");
        }

        JsonNode headerNode = parseJsonSegment(parts[0]);
        JsonNode algNode = headerNode.get("alg");
        if (algNode == null || !algNode.isTextual() || !FIXED_ALG.equals(algNode.asText())) {
            throw new InvalidTokenException("Unsupported token algorithm.");
        }

        JsonNode claims = parseJsonSegment(parts[1]);
        String issuer = requireTextClaim(claims, "iss");
        String audience = requireTextClaim(claims, "aud");
        String subject = requireTextClaim(claims, "sub");
        String rawUsername = requireTextClaim(claims, "githubUsername");
        String jti = requireTextClaim(claims, "jti");
        long iat = requireLongClaim(claims, "iat");
        long exp = requireLongClaim(claims, "exp");

        if (!properties.getJwt().getIssuer().equals(issuer)
                || !properties.getJwt().getAudience().equals(audience)) {
            throw new InvalidTokenException("Token issuer or audience mismatch.");
        }

        long nowEpoch = clock.instant().getEpochSecond();
        if (exp <= iat || nowEpoch >= exp) {
            throw new InvalidTokenException("Token is expired or has invalid timestamps.");
        }

        if (revokedTokenIds.getIfPresent(jti) != null) {
            throw new InvalidTokenException("Token has been revoked.");
        }

        GitHubUsername username;
        try {
            username = GitHubUsername.parse(rawUsername);
        } catch (IllegalArgumentException ex) {
            throw new InvalidTokenException("Invalid username claim.");
        }

        String avatarUrl = null;
        JsonNode avatarNode = claims.get("avatarUrl");
        if (avatarNode != null && avatarNode.isTextual() && !avatarNode.asText().isBlank()) {
            avatarUrl = avatarNode.asText();
        }

        return new AuthenticatedUser(subject, username.value(), avatarUrl, jti, Instant.ofEpochSecond(exp));
    }

    public void revokeTokenId(String tokenId) {
        if (tokenId != null && !tokenId.isBlank()) {
            revokedTokenIds.put(tokenId, clock.instant());
        }
    }

    public boolean isRevoked(String tokenId) {
        return tokenId != null && revokedTokenIds.getIfPresent(tokenId) != null;
    }

    private JsonNode parseJsonSegment(String base64UrlSegment) {
        try {
            byte[] decoded = B64_URL_DECODER.decode(base64UrlSegment);
            JsonNode node = objectMapper.readTree(decoded);
            if (node == null || !node.isObject()) {
                throw new InvalidTokenException("Invalid JWT segment.");
            }
            return node;
        } catch (InvalidTokenException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidTokenException("Malformed JWT JSON segment.");
        }
    }

    private String requireTextClaim(JsonNode claims, String field) {
        JsonNode node = claims.get(field);
        if (node == null || !node.isTextual() || node.asText().isBlank()) {
            throw new InvalidTokenException("Missing required claim.");
        }
        return node.asText();
    }

    private long requireLongClaim(JsonNode claims, String field) {
        JsonNode node = claims.get(field);
        if (node == null || !node.isIntegralNumber()) {
            throw new InvalidTokenException("Missing or non-integer timestamp claim.");
        }
        return node.longValue();
    }

    private byte[] computeHmac(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(signingKeyBytes, HMAC_ALGORITHM));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC computation unavailable.", ex);
        }
    }

    public record IssuedToken(String token, String tokenId, Instant expiresAt) {
    }

    public static final class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message) {
            super(message);
        }
    }
}
