package com.colima.bff.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

// siteId stays inside the bff
public record Store(long id, String name, String city, @JsonIgnore long siteId) {
}
