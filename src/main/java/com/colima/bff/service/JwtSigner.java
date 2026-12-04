package com.colima.bff.service;

import com.colima.bff.config.RsaKeys;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.core.io.Resource;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

final class JwtSigner {

    private final JWSSigner signer;

    JwtSigner(Resource privateKey) {
        this.signer = new RSASSASigner(RsaKeys.privateKey(privateKey));
    }

    String sign(JWTClaimsSet.Builder claims, Duration lifetime) {
        Instant now = Instant.now();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(lifetime)))
                .jwtID(UUID.randomUUID().toString())
                .build());
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("Cannot sign the token", e);
        }
        return jwt.serialize();
    }
}
