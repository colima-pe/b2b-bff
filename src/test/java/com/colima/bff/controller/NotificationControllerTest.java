package com.colima.bff.controller;

import com.colima.bff.TestAuth;
import com.colima.bff.TestContracts;
import com.colima.bff.TestcontainersConfiguration;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.noContent;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestAuth.class})
@SpringBootTest
@AutoConfigureMockMvc
class NotificationControllerTest {

    private static final String CONTRACT = "contracts/bff-notifications.yaml";
    private static final String STORE = "Ferretería El Constructor";

    @RegisterExtension
    static final WireMockExtension CCT = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void cctUrl(DynamicPropertyRegistry registry) {
        registry.add("CCT_BASE_URL", CCT::baseUrl);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void readsAndMarksNotificationsThroughCct() throws Exception {
        CCT.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/api/v1/notifications"))
                .willReturn(okJson("""
                        {"items":[{"id":1,"type":"ORDER_CONFIRMED","orderId":"CRT.PE.00000001","title":"Pago confirmado",
                          "message":"La orden fue pagada.","createdAt":"2026-12-05T15:00:00Z","read":false}],
                         "page":0,"size":20,"totalItems":1,"totalPages":1,"unread":1}
                        """)));
        CCT.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/api/v1/notifications/unread-count"))
                .willReturn(okJson("{\"unread\":1}")));
        CCT.stubFor(com.github.tomakehurst.wiremock.client.WireMock.put(anyUrl()).willReturn(noContent()));
        CCT.stubFor(com.github.tomakehurst.wiremock.client.WireMock.post(anyUrl()).willReturn(noContent()));
        String store = "?storeId=" + storeId(STORE);

        call(get("/api/v1/notifications" + store))
                .andExpect(status().isOk()).andExpect(TestContracts.matches(CONTRACT))
                .andExpect(jsonPath("$.items[0].title").value("Pago confirmado"));
        call(get("/api/v1/notifications/unread-count" + store))
                .andExpect(TestContracts.matches(CONTRACT)).andExpect(jsonPath("$.unread").value(1));
        call(put("/api/v1/notifications/1/read" + store))
                .andExpect(status().isNoContent()).andExpect(TestContracts.matches(CONTRACT));
        call(post("/api/v1/notifications/read-all" + store))
                .andExpect(status().isNoContent()).andExpect(TestContracts.matches(CONTRACT));

        CCT.verify(4, anyRequestedFor(anyUrl())
                .withHeader("Authorization", equalTo("Bearer token-for-b2b-cct")));
        TestContracts.assertRequestsMatch(CCT.findAll(anyRequestedFor(anyUrl())), "contracts/cct-notifications.yaml");
    }

    @ParameterizedTest
    @CsvSource({"404, 404", "500, 503", "403, 503"})
    void translatesTheErrorsOfCct(int fromCct, int expected) throws Exception {
        CCT.stubFor(com.github.tomakehurst.wiremock.client.WireMock.put(anyUrl())
                .willReturn(aResponse().withStatus(fromCct)));

        call(put("/api/v1/notifications/1/read?storeId=" + storeId(STORE)))
                .andExpect(status().is(expected)).andExpect(TestContracts.matches(CONTRACT));
    }

    @Test
    void rejectsForeignStoresWithoutCallingCct() throws Exception {
        call(get("/api/v1/notifications?storeId=" + storeId("Ferretería Pepito")))
                .andExpect(status().isForbidden()).andExpect(TestContracts.matches(CONTRACT));
        call(get("/api/v1/notifications/unread-count?storeId=0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/notifications?storeId=1")).andExpect(status().isUnauthorized());

        CCT.verify(0, anyRequestedFor(anyUrl()));
    }

    private long storeId(String name) {
        return jdbc.sql("SELECT id FROM store WHERE name = ?").param(name).query(Long.class).single();
    }

    private ResultActions call(MockHttpServletRequestBuilder request) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"maria@demo.test\",\"password\":\"colima-demo\"}"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
