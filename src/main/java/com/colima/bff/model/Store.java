package com.colima.bff.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

// siteId and countryCode stay inside the bff
public record Store(long id, String name, String city, @JsonIgnore long siteId, @JsonIgnore String countryCode) {
}
