# b2b-bff

## Local run

    ./dev-keys.sh      # creates keys/ (ignored by git), once
    ./mvnw spring-boot:run

The `dev` profile is the default. In production set `SPRING_PROFILES_ACTIVE=prod`,
`BFF_PRIVATE_KEY_LOCATION`,
`BFF_USER_PRIVATE_KEY_LOCATION`, `BFF_USER_PUBLIC_KEY_LOCATION`, `PIM_BASE_URL`, `OMS_BASE_URL`,
`KAFKA_BOOTSTRAP_SERVERS` and `BFF_DB_PASSWORD`.

Orders need Kafka and `b2b-oms`: creating and confirming wait for its reply.

Demo accounts: `pepito@demo.test` (two stores) and `maria@demo.test`, password `colima-demo`.

## Tests

    make test       # unit and component tests, fails below 80 % coverage
    make test-u     # unit tests only
    make test-ct    # component tests only (needs Docker)

Test classes are named `<Class>Test`; component tests carry `@Tag("component")`.

## Contracts

`contracts/` is the agreed API. Component tests fail when a response does not match it,
or when an endpoint exists on only one side.
`oms-order-commands.yaml` is a copy of the one in `b2b-oms`, which owns it: update both together. In dev, Swagger UI is at
http://localhost:8080/swagger-ui.html.
