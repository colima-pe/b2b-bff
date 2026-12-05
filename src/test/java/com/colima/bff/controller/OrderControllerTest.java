package com.colima.bff.controller;

import com.colima.bff.TestAuth;
import com.colima.bff.TestContracts;
import com.colima.bff.TestOms;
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
import tools.jackson.databind.JsonNode;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestAuth.class, TestOms.class})
@SpringBootTest(properties = "bff.clients.oms.reply-timeout=5s")
@AutoConfigureMockMvc
class OrderControllerTest {

    private static final String CONTRACT = "contracts/bff-orders.yaml";
    private static final String STORE = "Ferretería El Constructor";

    @RegisterExtension
    static final WireMockExtension OMS = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void omsUrl(DynamicPropertyRegistry registry) {
        registry.add("bff.clients.oms.base-url", OMS::baseUrl);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestOms.FakeOms fakeOms;

    @Test
    void createsAnOrderThroughKafka() throws Exception {
        UUID key = UUID.randomUUID();

        create(key, 10).andExpect(status().isCreated())
                .andExpect(TestContracts.matches(CONTRACT))
                .andExpect(jsonPath("$.orderId").value(TestOms.ORDER_ID))
                .andExpect(jsonPath("$.siteId").doesNotExist());
        create(key, 10).andExpect(status().isCreated());

        JsonNode first = fakeOms.received.get(fakeOms.received.size() - 2);
        JsonNode retry = fakeOms.received.getLast();
        assertThat(retry.path("sourceId")).isEqualTo(first.path("sourceId"));
        assertThat(first.path("countryCode").asString()).isEqualTo("PE");
        assertThat(first.path("siteId").asInt()).isEqualTo(1);
        assertExchangeHonorsTheContract("CreateOrderCommand");
    }

    @ParameterizedTest
    @CsvSource({"96, 202", "97, 409", "99, 503"})
    void translatesTheReplyOfOms(int choice, int expected) throws Exception {
        create(UUID.randomUUID(), choice)
                .andExpect(status().is(expected))
                .andExpect(TestContracts.matches(CONTRACT));
    }

    @ParameterizedTest
    @CsvSource({"295, 200", "97, 409", "98, 404"})
    void confirmsAnOrder(int amount, int expected) throws Exception {
        call(post("/api/v1/orders/" + TestOms.ORDER_ID + "/confirmation")
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeId\":%d,\"amount\":%d,\"currency\":\"PEN\"}".formatted(storeId(STORE), amount)))
                .andExpect(status().is(expected))
                .andExpect(TestContracts.matches(CONTRACT));
        assertExchangeHonorsTheContract("ConfirmOrderCommand");
    }

    @ParameterizedTest
    @CsvSource({"CRT.PE.00000001, 200", "CRT.PE.00000097, 409", "CRT.PE.00000098, 404"})
    void cancelsAnOrder(String orderId, int expected) throws Exception {
        call(post("/api/v1/orders/" + orderId + "/cancellation")
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeId\":%d}".formatted(storeId(STORE))))
                .andExpect(status().is(expected))
                .andExpect(TestContracts.matches(CONTRACT));
        assertExchangeHonorsTheContract("CancelOrderCommand");
    }

    @Test
    void readsOrdersFromOms() throws Exception {
        OMS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/api/v1/orders"))
                .willReturn(okJson("{\"items\":[%s],\"page\":0,\"size\":20,\"totalItems\":1,\"totalPages\":1}"
                        .formatted(TestOms.ORDER.formatted("CREATED")))));
        OMS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/api/v1/orders/" + TestOms.ORDER_ID))
                .willReturn(okJson(TestOms.ORDER.formatted("CREATED"))));

        call(get("/api/v1/orders?storeId=" + storeId(STORE)))
                .andExpect(status().isOk()).andExpect(TestContracts.matches(CONTRACT));
        call(get("/api/v1/orders/" + TestOms.ORDER_ID + "?storeId=" + storeId(STORE)))
                .andExpect(status().isOk()).andExpect(TestContracts.matches(CONTRACT));
    }

    @ParameterizedTest
    @CsvSource({"404, 404", "500, 503"})
    void translatesQueryErrors(int fromOms, int expected) throws Exception {
        OMS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(anyUrl()).willReturn(aResponse().withStatus(fromOms)));

        call(get("/api/v1/orders/" + TestOms.ORDER_ID + "?storeId=" + storeId(STORE)))
                .andExpect(status().is(expected)).andExpect(TestContracts.matches(CONTRACT));
    }

    @Test
    void rejectsForeignStoresAndInvalidRequests() throws Exception {
        call(get("/api/v1/orders?storeId=" + storeId("Ferretería Pepito")))
                .andExpect(status().isForbidden()).andExpect(TestContracts.matches(CONTRACT));
        call(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeId\":1,\"lines\":[{\"productId\":1,\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());
        create(UUID.randomUUID(), 0).andExpect(status().isBadRequest());
    }

    // The command sent and the reply of the fake oms, so neither side drifts
    private void assertExchangeHonorsTheContract(String command) {
        TestContracts.assertMatchesCommandContract(command, fakeOms.received.getLast().toString());
        TestContracts.assertMatchesCommandContract("OrderReply", fakeOms.replied.getLast());
    }

    private ResultActions create(UUID key, int quantity) throws Exception {
        return call(post("/api/v1/orders")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeId\":%d,\"lines\":[{\"productId\":1,\"quantity\":%d}]}"
                        .formatted(storeId(STORE), quantity)));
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
