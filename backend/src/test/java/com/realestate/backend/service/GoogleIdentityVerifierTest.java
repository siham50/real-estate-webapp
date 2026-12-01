package com.realestate.backend.service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import java.time.Instant;
import java.util.Date;
import static org.junit.jupiter.api.Assertions.*;

class GoogleIdentityVerifierTest {
    private String signed(RSAKey key, String issuer, String audience, boolean verified, long validity) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(issuer).audience(audience).subject("12345")
                .claim("email", "a@example.test").claim("email_verified", verified)
                .expirationTime(Date.from(Instant.now().plusSeconds(validity))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    @Test void validatesSignatureAndGoogleClaimsBeforeAcceptingIdentity() throws Exception {
        var key = new RSAKeyGenerator(2048).generate();
        var verifier = new GoogleIdentityVerifier("urbanet", NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build());
        String issuer = "https://accounts.google.com";
        String valid = signed(key, issuer, "urbanet", true, 600);
        assertEquals(new GoogleIdentityVerifier.Identity("12345", "a@example.test"), verifier.verify(valid));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(signed(key, issuer, "other", true, 600)));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(signed(key, "https://other.test", "urbanet", true, 600)));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(signed(key, issuer, "urbanet", false, 600)));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(signed(key, issuer, "urbanet", true, -600)));
        var otherKey = new RSAKeyGenerator(2048).generate();
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(signed(otherKey, issuer, "urbanet", true, 600)));
    }
}
