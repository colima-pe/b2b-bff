package com.colima.bff.service;

import com.colima.bff.config.TokenProperties;
import com.nimbusds.jwt.JWTClaimsSet;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(TokenProperties.class)
public class ServiceTokenIssuer {

    private final TokenProperties properties;
    private final JwtSigner signer;

    ServiceTokenIssuer(TokenProperties properties) {
        this.properties = properties;
        this.signer = new JwtSigner(properties.privateKey());
    }

    // One short-lived token per target service
    public String issue(String audience, String scope) {
        return signer.sign(new JWTClaimsSet.Builder()
                .issuer(properties.issuer())
                .audience(audience)
                .claim("scope", scope), properties.lifetime());
    }
}
