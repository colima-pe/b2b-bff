package com.colima.bff;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import org.springframework.test.web.servlet.ResultMatcher;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;

// Checks a request and its response against a contract in contracts/
public final class TestContracts {

    private TestContracts() {
    }

    public static ResultMatcher matches(String contract) {
        // The validator rejects the reserved .test domain of the demo accounts
        LevelResolver levels = LevelResolver.create()
                .withLevel("validation.request.body.schema.format.email", ValidationReport.Level.IGNORE)
                .build();
        return openApi().isValid(OpenApiInteractionValidator.createFor(contract).withLevelResolver(levels).build());
    }
}
