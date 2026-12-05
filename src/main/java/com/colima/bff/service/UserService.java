package com.colima.bff.service;

import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    // Translates the account of a user token into our user
    public long activeUserId(String subject) {
        return users.findActiveId(UUID.fromString(subject)).orElseThrow(StoreAccessDeniedException::new);
    }
}
