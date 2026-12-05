package com.colima.bff.client;

import com.colima.bff.model.AuthToken;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.model.ServiceToken;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

// All calls to b2b-auth, see contracts/auth-login.yaml and auth-token.yaml; its public keys are read by the token decoder
@HttpExchange
public interface AuthClient {

    @PostExchange(value = "/users/token", contentType = "application/json")
    AuthToken userToken(@RequestBody LoginRequest credentials);

    @PostExchange(value = "/oauth/token", contentType = "application/x-www-form-urlencoded")
    ServiceToken serviceToken(@RequestBody MultiValueMap<String, String> form);
}
