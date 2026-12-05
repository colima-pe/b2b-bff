package com.colima.bff.repository;

import com.colima.bff.TestAuth;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.Store;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class, TestAuth.class})
@SpringBootTest
class UserRepositoryTest {

    @Autowired
    UserRepository users;

    @Test
    void findsOnlyActiveAccountsByIdentity() {
        UUID baja = UUID.fromString("00000000-0000-4000-8000-000000000003");

        assertThat(users.findActiveByIdentity(UUID.fromString(TestAuth.MARIA))).isPresent();
        assertThat(users.findActiveByIdentity(baja)).isEmpty();
        assertThat(users.findActiveId(baja)).isEmpty();
    }

    @Test
    void findsOnlyTheStoresOfTheUser() {
        long pepito = users.findActiveId(UUID.fromString(TestAuth.PEPITO)).orElseThrow();
        long maria = users.findActiveId(UUID.fromString(TestAuth.MARIA)).orElseThrow();
        Store store = users.findActiveStores(pepito).getFirst();

        assertThat(users.findActiveStore(pepito, store.id())).contains(store);
        assertThat(users.findActiveStore(maria, store.id())).isEmpty();
    }
}
