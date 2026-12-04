# b2b-bff

## Local run

    ./dev-keys.sh      # creates keys/ (ignored by git), once
    ./mvnw spring-boot:run

The `dev` profile is the default. In production set `SPRING_PROFILES_ACTIVE=prod`,
`BFF_PRIVATE_KEY_LOCATION`,
`BFF_USER_PRIVATE_KEY_LOCATION`, `BFF_USER_PUBLIC_KEY_LOCATION`, `PIM_BASE_URL` and `BFF_DB_PASSWORD`.

Demo accounts: `pepito@demo.test` (two stores) and `maria@demo.test`, password `colima-demo`.
