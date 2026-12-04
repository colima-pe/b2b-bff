package com.colima.bff.model;

import java.util.List;

public record User(long id, String email, String fullName, String jobTitle, List<Store> stores) {
}
