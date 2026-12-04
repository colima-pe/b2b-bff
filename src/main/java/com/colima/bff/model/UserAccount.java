package com.colima.bff.model;

public record UserAccount(long id, String email, String passwordHash, String fullName, String jobTitle) {
}
