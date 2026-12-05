package com.colima.bff.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

// subject is the account in b2b-auth
public record AuthToken(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("expires_in") long expiresIn,
        UUID subject) {
}
