package com.colima.bff.controller;

import com.colima.bff.TestAuth;
import com.colima.bff.TestContracts;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class, TestAuth.class})
@SpringBootTest
@AutoConfigureMockMvc
class CatalogControllerTest {

    private static final String CONTRACT = "contracts/bff-catalog.yaml";

    @RegisterExtension
    static final WireMockExtension PIM = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void pimUrl(DynamicPropertyRegistry registry) {
        registry.add("PIM_BASE_URL", PIM::baseUrl);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void asksPimForTheSiteOfTheStore() throws Exception {
        stubProducts();

        call("maria@demo.test", "/api/v1/products?storeId=" + storeId("Ferretería El Constructor") + "&siteId=2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        PIM.verify(getRequestedFor(urlPathEqualTo("/api/v1/products")).withQueryParam("siteId", equalTo("1")));
    }

    @Test
    void forbidsAnotherUsersStoreWithoutCallingPim() throws Exception {
        call("maria@demo.test", "/api/v1/products?storeId=" + storeId("Ferretería Pepito"))
                .andExpect(status().isForbidden());
        call("maria@demo.test", "/api/v1/products?storeId=999999")
                .andExpect(status().isForbidden())
                .andExpect(TestContracts.matches(CONTRACT));

        PIM.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void listsBrands() throws Exception {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/brands")).willReturn(okJson("[{\"id\":1,\"name\":\"Cumbre\"}]")));

        call("maria@demo.test", "/api/v1/brands")
                .andExpect(TestContracts.matches(CONTRACT))
                .andExpect(jsonPath("$[0].name").value("Cumbre"));
    }

    @Test
    void returnsProductsAsTheContractSays() throws Exception {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/products")).willReturn(okJson("""
                {"items":[{"id":1,"sku":"CEM-001","name":"Cemento Portland Tipo I","description":null,
                  "brand":{"id":1,"name":"Cumbre"},"category":"Cemento","unit":"bolsa 42.5 kg",
                  "price":29.50,"minQuantity":10,"availableStock":500,
                  "imageUrl":"/media/colima-public/pim/products/1/a.webp"}],
                 "page":0,"size":20,"totalItems":1,"totalPages":1}
                """)));

        call("maria@demo.test", "/api/v1/products?storeId=" + storeId("Ferretería El Constructor"))
                .andExpect(status().isOk())
                .andExpect(TestContracts.matches(CONTRACT));
    }

    @Test
    void answers503WhenPimFails() throws Exception {
        PIM.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(500)));

        call("maria@demo.test", "/api/v1/brands")
                .andExpect(status().isServiceUnavailable())
                .andExpect(TestContracts.matches(CONTRACT));
    }

    @Test
    void requiresAUserToken() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/brands"))
                .andExpect(status().isUnauthorized())
                .andExpect(TestContracts.matches(CONTRACT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?storeId=0", "?storeId=abc", "?storeId=1&size=101", "?storeId=1&page=-1"})
    void rejectsInvalidParameters(String query) throws Exception {
        call("maria@demo.test", "/api/v1/products" + query).andExpect(status().isBadRequest());
    }

    private void stubProducts() {
        PIM.stubFor(get(urlPathEqualTo("/api/v1/products")).willReturn(okJson(
                "{\"items\":[],\"page\":0,\"size\":20,\"totalItems\":0,\"totalPages\":0}")));
    }

    private long storeId(String name) {
        return jdbc.sql("SELECT id FROM store WHERE name = ?").param(name).query(Long.class).single();
    }

    private ResultActions call(String email, String url) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"colima-demo\"}".formatted(email)))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                .header("Authorization", "Bearer " + token));
    }
}
