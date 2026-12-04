package com.colima.bff;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@TestConfiguration(proxyBeanMethods = false)
public class TestSigningKeys {

    public static final KeyPair KEYS = newKeyPair();

    public static final KeyPair USER_KEYS = newKeyPair();

    @Bean
    static DynamicPropertyRegistrar signingKeys() {
        String service = "file:" + write("PRIVATE KEY", KEYS.getPrivate().getEncoded());
        String userPrivate = "file:" + write("PRIVATE KEY", USER_KEYS.getPrivate().getEncoded());
        String userPublic = "file:" + write("PUBLIC KEY", USER_KEYS.getPublic().getEncoded());
        return registry -> {
            registry.add("BFF_PRIVATE_KEY_LOCATION", () -> service);
            registry.add("BFF_USER_PRIVATE_KEY_LOCATION", () -> userPrivate);
            registry.add("BFF_USER_PUBLIC_KEY_LOCATION", () -> userPublic);
        };
    }

    private static KeyPair newKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path write(String type, byte[] key) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(key);
        try {
            Path file = Files.createTempFile("bff", ".pem");
            file.toFile().deleteOnExit();
            return Files.writeString(file, "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
