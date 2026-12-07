package com.gitupskill.security.ratelimit;

import com.gitupskill.security.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Resolves the canonical client IP key safely:
 * - Only trusts X-Forwarded-For when the direct socket peer belongs to an explicit trusted proxy allowlist.
 * - Traverses X-Forwarded-For right-to-left to pick the first untrusted hop (defending against spoofed prefixes).
 * - Never performs DNS resolution on untrusted headers (strict IP literal parsing only).
 * - Normalizes IPv6 clients to their /64 prefix so host-bit cycling cannot bypass quotas.
 */
@Component
public class ClientIpResolver {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final Pattern IPV4_LITERAL = Pattern.compile("^[0-9]{1,3}(\\.[0-9]{1,3}){3}$");
    private static final Pattern IPV6_LITERAL = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");

    private final List<CidrMatcher> trustedProxies;

    public ClientIpResolver(SecurityProperties properties) {
        this.trustedProxies = new ArrayList<>();
        for (String entry : properties.getRateLimit().getTrustedProxies()) {
            if (entry != null && !entry.isBlank()) {
                this.trustedProxies.add(CidrMatcher.parse(entry.trim()));
            }
        }
    }

    public String resolveCanonicalKey(HttpServletRequest request) {
        String remoteAddr = sanitizeLiteral(request.getRemoteAddr());
        InetAddress peerAddress = parseIpLiteral(remoteAddr);
        if (peerAddress == null) {
            return "unknown";
        }

        if (!isTrustedProxy(peerAddress)) {
            return canonicalize(peerAddress);
        }

        String xff = request.getHeader(X_FORWARDED_FOR);
        if (xff == null || xff.isBlank()) {
            return canonicalize(peerAddress);
        }

        String[] hops = xff.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String candidate = sanitizeLiteral(hops[i]);
            InetAddress hopAddress = parseIpLiteral(candidate);
            if (hopAddress == null) {
                // Malformed/forged hop -> stop trusting XFF and fall back to verified peer
                return canonicalize(peerAddress);
            }
            if (!isTrustedProxy(hopAddress)) {
                return canonicalize(hopAddress);
            }
        }
        return canonicalize(peerAddress);
    }

    private boolean isTrustedProxy(InetAddress address) {
        for (CidrMatcher matcher : trustedProxies) {
            if (matcher.matches(address)) {
                return true;
            }
        }
        return false;
    }

    static String canonicalize(InetAddress address) {
        if (address instanceof Inet4Address) {
            return address.getHostAddress();
        }
        if (address instanceof Inet6Address) {
            byte[] bytes = address.getAddress();
            int g0 = ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
            int g1 = ((bytes[2] & 0xFF) << 8) | (bytes[3] & 0xFF);
            int g2 = ((bytes[4] & 0xFF) << 8) | (bytes[5] & 0xFF);
            int g3 = ((bytes[6] & 0xFF) << 8) | (bytes[7] & 0xFF);
            return String.format("%x:%x:%x:%x::/64", g0, g1, g2, g3);
        }
        return address.getHostAddress();
    }

    private static String sanitizeLiteral(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() > 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        int zoneIdx = trimmed.indexOf('%');
        if (zoneIdx > 0) {
            trimmed = trimmed.substring(0, zoneIdx);
        }
        return trimmed;
    }

    private static InetAddress parseIpLiteral(String literal) {
        if (literal == null || literal.isEmpty()) {
            return null;
        }
        boolean isV4 = IPV4_LITERAL.matcher(literal).matches();
        boolean isV6 = !isV4 && literal.contains(":") && IPV6_LITERAL.matcher(literal).matches();
        if (!isV4 && !isV6) {
            return null;
        }
        try {
            return InetAddress.getByName(literal);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private record CidrMatcher(byte[] networkBytes, int prefixBits) {

        static CidrMatcher parse(String spec) {
            String[] parts = spec.split("/", 2);
            InetAddress addr = parseIpLiteral(sanitizeLiteral(parts[0]));
            if (addr == null) {
                throw new IllegalArgumentException("Invalid trusted proxy IP/CIDR: " + spec);
            }
            byte[] rawBytes = addr.getAddress();
            int maxBits = rawBytes.length * 8;
            int prefix = maxBits;
            if (parts.length == 2) {
                prefix = Integer.parseInt(parts[1].trim());
                if (prefix < 0 || prefix > maxBits) {
                    throw new IllegalArgumentException("Invalid CIDR prefix length in: " + spec);
                }
            }
            return new CidrMatcher(rawBytes, prefix);
        }

        boolean matches(InetAddress candidate) {
            byte[] candidateBytes = candidate.getAddress();
            if (candidateBytes.length != networkBytes.length) {
                return false;
            }
            int fullBytes = prefixBits / 8;
            int remainingBits = prefixBits % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (candidateBytes[i] != networkBytes[i]) {
                    return false;
                }
            }
            if (remainingBits > 0) {
                int mask = (0xFF << (8 - remainingBits)) & 0xFF;
                return (candidateBytes[fullBytes] & mask) == (networkBytes[fullBytes] & mask);
            }
            return true;
        }
    }
}
