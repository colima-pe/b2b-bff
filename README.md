# b2b-bff

## Local run

    # b2b-auth must be running: it signs users in and issues the tokens for b2b-pim and b2b-oms
    ./mvnw spring-boot:run

The `dev` profile is the default. In production set `SPRING_PROFILES_ACTIVE=prod`,
`AUTH_BASE_URL`, `B2B_BFF_CLIENT_SECRET`, `PIM_BASE_URL`, `OMS_BASE_URL`, `CCT_BASE_URL`,
`KAFKA_BOOTSTRAP_SERVERS` and `BFF_DB_PASSWORD`.

Orders need Kafka and `b2b-oms`: creating and confirming wait for its reply.

Demo accounts: `pepito@demo.test` (two stores) and `maria@demo.test`, password `colima-demo`.

## Service tokens

`PIM_AUDIENCE`, `PIM_SCOPE`, `OMS_AUDIENCE`, `OMS_SCOPE`, `CCT_AUDIENCE` and `CCT_SCOPE` override what is asked for each target;
`b2b-auth` only grants what its `clients.json` allows.

## Tests

    make test       # unit and component tests, fails below 80 % coverage
    make test-u     # unit tests only
    make test-ct    # component tests only (needs Docker)

Test classes are named `<Class>Test`; component tests carry `@Tag("component")`.

## Contracts

`contracts/` is the agreed API. Component tests fail when a response does not match it,
or when an endpoint exists on only one side.
`oms-order-commands.yaml`, `cct-notifications.yaml`, `auth-login.yaml` and `auth-token.yaml` are copies of
the ones in `b2b-oms`, `b2b-cct` and `b2b-auth`, which own them: update both together. In dev, Swagger UI is at
http://localhost:8080/swagger-ui.html.
