package com.colima.bff.model;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, User user) {
}
