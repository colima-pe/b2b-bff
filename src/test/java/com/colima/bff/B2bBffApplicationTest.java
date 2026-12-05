package com.colima.bff;

import io.swagger.v3.parser.OpenAPIV3Parser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestAuth.class})
@SpringBootTest
class B2bBffApplicationTest {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mappings;

    // Fails when an endpoint is added or removed without updating the contracts
    @Test
    void exposesExactlyTheEndpointsOfTheContracts() {
        Set<String> documented = Stream.of("contracts/bff-auth.yaml", "contracts/bff-catalog.yaml",
                        "contracts/bff-orders.yaml", "contracts/bff-notifications.yaml")
                .flatMap(contract -> new OpenAPIV3Parser().read(contract).getPaths().entrySet().stream())
                .flatMap(path -> path.getValue().readOperationsMap().keySet().stream()
                        .map(method -> method.name() + " /api/v1" + path.getKey()))
                .collect(Collectors.toSet());
        Set<String> implemented = mappings.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream()
                        .filter(pattern -> pattern.startsWith("/api/"))
                        .flatMap(pattern -> info.getMethodsCondition().getMethods().stream()
                                .map(method -> method.name() + " " + pattern)))
                .collect(Collectors.toSet());

        assertThat(implemented).isEqualTo(documented);
    }
}
