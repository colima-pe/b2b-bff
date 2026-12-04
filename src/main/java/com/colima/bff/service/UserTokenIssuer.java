package com.colima.bff.service;

import com.colima.bff.config.UserTokenProperties;
import com.colima.bff.model.Store;
import com.colima.bff.model.User;
import com.nimbusds.jwt.JWTClaimsSet;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(UserTokenProperties.class)
public class UserTokenIssuer {

    private final UserTokenProperties properties;
    private final JwtSigner signer;

    UserTokenIssuer(UserTokenProperties properties) {
        this.properties = properties;
        this.signer = new JwtSigner(properties.privateKey());
    }

    public String issue(User user) {
        return signer.sign(new JWTClaimsSet.Builder()
                .issuer(properties.issuer())
                .audience(properties.audience())
                .subject(String.valueOf(user.id()))
                .claim("email", user.email())
                .claim("name", user.fullName())
                .claim("jobTitle", user.jobTitle())
                .claim("stores", user.stores().stream().map(Store::id).toList()), properties.lifetime());
    }

    public long lifetimeSeconds() {
        return properties.lifetime().toSeconds();
    }
}
