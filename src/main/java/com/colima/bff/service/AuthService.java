package com.colima.bff.service;

import com.colima.bff.config.UserTokenIssuer;
import com.colima.bff.exception.InvalidCredentialsException;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.model.LoginResponse;
import com.colima.bff.model.User;
import com.colima.bff.model.UserAccount;
import com.colima.bff.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final UserTokenIssuer tokens;
    private final String unknownUserHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, UserTokenIssuer tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.unknownUserHash = passwords.encode("unknown-user");
    }

    public LoginResponse login(LoginRequest request) {
        Optional<UserAccount> found = users.findActiveByEmail(request.email());
        // Always compare a hash so unknown emails take the same time
        boolean matches = passwords.matches(
                request.password(), found.map(UserAccount::passwordHash).orElse(unknownUserHash));
        if (found.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        UserAccount account = found.get();
        User user = new User(account.id(), account.email(), account.fullName(), account.jobTitle(),
                users.findActiveStores(account.id()));
        return new LoginResponse(tokens.issue(user), "Bearer", tokens.lifetimeSeconds(), user);
    }
}
