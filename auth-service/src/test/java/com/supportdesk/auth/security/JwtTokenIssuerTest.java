package com.supportdesk.auth.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.supportdesk.auth.accounts.domain.UserAccount;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Clock;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenIssuerTest {

    @Test
    void issuesATokenThatVerifiesWithTheRsaPublicKeyOnly() throws Exception {
        var rsaKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
        var properties = new JwtProperties("http://issuer.test", Duration.ofMinutes(15));
        var clock = Clock.systemUTC();   // the decoder checks expiry against the real clock
        var issuer = new JwtTokenIssuer(encoder, properties, clock);
        var account = UserAccount.register("chuks@example.com", "$2a$hash", clock.instant());

        var token = issuer.issue(account);

        var decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
        var jwt = decoder.decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo(account.getId().toString());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("http://issuer.test");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getClaims()).doesNotContainKey("email");   // no personal data in the token
    }
}