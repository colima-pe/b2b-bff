package com.colima.bff;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.SimpleRequest;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.test.web.servlet.ResultMatcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.assertj.core.api.Assertions.assertThat;

// Checks HTTP exchanges and Kafka messages against the contracts in contracts/
public final class TestContracts {

    private static final Path COMMANDS = Path.of("contracts/oms-order-commands.yaml");

    private TestContracts() {
    }

    // Last request received by a fake b2b-auth, and what it answered
    public static void assertLastExchangeMatchesAuthContract(WireMockServer server, String contract) {
        ServeEvent exchange = server.getAllServeEvents().getFirst();
        SimpleRequest request = SimpleRequest.Builder.post(exchange.getRequest().getUrl())
                .withHeader("Authorization", exchange.getRequest().getHeader("Authorization"))
                .withContentType(exchange.getRequest().getHeader("Content-Type"))
                .withBody(exchange.getRequest().getBodyAsString())
                .build();
        SimpleResponse response = SimpleResponse.Builder.status(exchange.getResponse().getStatus())
                .withContentType("application/json")
                .withBody(exchange.getResponse().getBodyAsString())
                .build();
        ValidationReport report = validator(contract).validate(request, response);
        assertThat(report.hasErrors()).as(report.getMessages().toString()).isFalse();
    }

    // Every request a fake service received must be one its contract allows
    public static void assertRequestsMatch(List<LoggedRequest> requests, String contract) {
        assertThat(requests).isNotEmpty().allSatisfy(logged -> {
            URI url = URI.create(logged.getUrl());
            SimpleRequest.Builder request = new SimpleRequest.Builder(logged.getMethod().getName(), url.getPath())
                    .withHeader("Authorization", logged.getHeader("Authorization"));
            logged.getQueryParams().forEach((name, value) -> request.withQueryParam(name, value.values()));
            ValidationReport report = validator(contract).validateRequest(request.build());
            assertThat(report.hasErrors()).as(report.getMessages().toString()).isFalse();
        });
    }

    public static void assertMatchesCommandContract(String schemaName, String message) {
        assertThat(commandSchema(schemaName).validate(message, InputFormat.JSON,
                context -> context.executionConfig(config -> config.formatAssertionsEnabled(true))))
                .as("%s: %s", schemaName, message)
                .isEmpty();
    }

    // The contract itself is the schema document, pointing at one of its components
    private static Schema commandSchema(String name) {
        try {
            ObjectNode contract = (ObjectNode) new YAMLMapper().readTree(COMMANDS.toFile());
            contract.put("$ref", "#/components/schemas/" + name);
            return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                    .getSchema(new ObjectMapper().writeValueAsString(contract), InputFormat.JSON);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static ResultMatcher matches(String contract) {
        return openApi().isValid(validator(contract));
    }

    // The validator rejects the reserved .test domain of the demo accounts
    private static OpenApiInteractionValidator validator(String contract) {
        LevelResolver levels = LevelResolver.create()
                .withLevel("validation.request.body.schema.format.email", ValidationReport.Level.IGNORE)
                .build();
        return OpenApiInteractionValidator.createFor(contract).withLevelResolver(levels).build();
    }
}
