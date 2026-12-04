package com.colima.bff.config;

import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

public final class RsaKeys {

    private RsaKeys() {
    }

    public static RSAPrivateKey privateKey(Resource resource) {
        try (InputStream input = resource.getInputStream()) {
            return RsaKeyConverters.pkcs8().convert(input);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource.getDescription(), e);
        }
    }

    public static RSAPublicKey publicKey(Resource resource) {
        try (InputStream input = resource.getInputStream()) {
            return RsaKeyConverters.x509().convert(input);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource.getDescription(), e);
        }
    }
}
