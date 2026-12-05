package com.colima.bff.service;

import com.colima.bff.client.AuthClient;
import com.colima.bff.exception.InvalidCredentialsException;
import com.colima.bff.exception.LoginUnavailableException;
import com.colima.bff.model.AuthToken;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.model.LoginResponse;
import com.colima.bff.model.User;
import com.colima.bff.model.UserAccount;
import com.colima.bff.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

@Service
public class AuthService {

    private final AuthClient auth;
    private final UserRepository users;

    public AuthService(AuthClient auth, UserRepository users) {
        this.auth = auth;
        this.users = users;
    }

    // b2b-auth checks the password; the profile and stores are ours
    public LoginResponse login(LoginRequest request) {
        AuthToken token = requestToken(request);
        UserAccount account = users.findActiveByIdentity(token.subject())
                .orElseThrow(InvalidCredentialsException::new);
        User user = new User(account.id(), account.email(), account.fullName(), account.jobTitle(),
                users.findActiveStores(account.id()));
        return new LoginResponse(token.accessToken(), "Bearer", token.expiresIn(), user);
    }

    private AuthToken requestToken(LoginRequest request) {
        try {
            return auth.userToken(request);
        } catch (HttpClientErrorException.Unauthorized e) {
            // A 401 may also mean our own client secret is wrong
            if (e.getResponseBodyAsString().contains("\"invalid_credentials\"")) {
                throw new InvalidCredentialsException();
            }
            throw new LoginUnavailableException(e);
        } catch (RestClientException e) {
            throw new LoginUnavailableException(e);
        }
    }
}
