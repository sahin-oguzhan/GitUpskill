package com.gitupskill.security.ratelimit;

import com.gitupskill.security.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    private ClientIpResolver resolver;

    @BeforeEach
    void setUp() {
        SecurityProperties properties = new SecurityProperties();
        properties.getRateLimit().setTrustedProxies(List.of("10.0.0.0/8", "127.0.0.1", "::1"));
        resolver = new ClientIpResolver(properties);
    }

    @Test
    void ignoresForgedForwardedHeaderFromUntrustedPeer() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.50");
        request.addHeader("X-Forwarded-For", "198.51.100.99");

        assertThat(resolver.resolveCanonicalKey(request)).isEqualTo("203.0.113.50");
    }

    @Test
    void selectsRightMostUntrustedHopWhenPeerIsTrustedProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.15");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 198.51.100.25, 10.0.0.2");

        assertThat(resolver.resolveCanonicalKey(request)).isEqualTo("198.51.100.25");
    }

    @Test
    void groupsIpv6AddressesInSameSlash64Subnet() {
        MockHttpServletRequest req1 = new MockHttpServletRequest();
        req1.setRemoteAddr("2001:db8:abcd:1234::1");

        MockHttpServletRequest req2 = new MockHttpServletRequest();
        req2.setRemoteAddr("2001:db8:abcd:1234:ffff:eeee:dddd:cccc");

        String key1 = resolver.resolveCanonicalKey(req1);
        String key2 = resolver.resolveCanonicalKey(req2);

        assertThat(key1).isEqualTo("2001:db8:abcd:1234::/64");
        assertThat(key2).isEqualTo(key1);
    }

    @Test
    void rejectsMalformedForwardedHostnameWithoutDnsLookup() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.15");
        request.addHeader("X-Forwarded-For", "attacker.invalid.hostname");

        assertThat(resolver.resolveCanonicalKey(request)).isEqualTo("10.0.0.15");
    }
}
