package com.colima.bff.client;

import com.colima.bff.TestAuth;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.ProductPage;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClientException;

import java.security.interfaces.RSAPublicKey;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class, TestAuth.class})
@SpringBootTest
class PimClientTest {

    @RegisterExtension
    static final WireMockExtension PIM = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void pimUrl(DynamicPropertyRegistry registry) {
        registry.add("PIM_BASE_URL", PIM::baseUrl);
    }

    @Autowired
    PimClient pim;

    @Test
    void sendsParametersAndMapsProducts() {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/products")).willReturn(okJson("""
                {"items":[{"id":1,"sku":"CEM-001","name":"Cemento Portland Tipo I","description":null,
                  "brand":{"id":1,"name":"Cumbre"},"category":"Cemento","unit":"bolsa 42.5 kg",
                  "price":29.50,"minQuantity":10,"availableStock":500,"imageUrl":null}],
                 "page":0,"size":20,"totalItems":1,"totalPages":1}
                """)));

        ProductPage page = pim.products(2, 1, null, 0, 20);

        assertThat(page.items()).singleElement().satisfies(product -> {
            assertThat(product.brand().name()).isEqualTo("Cumbre");
            assertThat(product.price()).isEqualByComparingTo("29.50");
        });
        PIM.verify(getRequestedFor(urlPathEqualTo("/api/v1/products"))
                .withQueryParam("siteId", equalTo("2"))
                .withQueryParam("storeId", equalTo("1"))
                .withoutQueryParam("brandId"));
    }

    @Test
    void sendsTheBrandFilter() {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/products")).willReturn(okJson(
                "{\"items\":[],\"page\":0,\"size\":20,\"totalItems\":0,\"totalPages\":0}")));

        pim.products(2, 1, 1L, 0, 20);

        PIM.verify(getRequestedFor(urlPathEqualTo("/api/v1/products")).withQueryParam("brandId", equalTo("1")));
    }

    @Test
    void signsAShortLivedTokenForPim() throws Exception {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/brands")).willReturn(okJson("[{\"id\":1,\"name\":\"Cumbre\"}]")));

        pim.brands();

        String header = PIM.getAllServeEvents().getFirst().getRequest().getHeader("Authorization");
        SignedJWT jwt = SignedJWT.parse(header.replace("Bearer ", ""));
        JWTClaimsSet claims = jwt.getJWTClaimsSet();
        assertThat(jwt.verify(new RSASSAVerifier((RSAPublicKey) TestSigningKeys.KEYS.getPublic()))).isTrue();
        assertThat(claims.getIssuer()).isEqualTo("b2b-bff");
        assertThat(claims.getAudience()).containsExactly("b2b-pim");
        assertThat(claims.getStringClaim("scope")).isEqualTo("catalog:read");
        assertThat(Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant()))
                .isEqualTo(Duration.ofMinutes(2));
    }

    @Test
    void failsWhenPimAnswersAnError() {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/brands")).willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(pim::brands).isInstanceOf(RestClientException.class);
    }
}
