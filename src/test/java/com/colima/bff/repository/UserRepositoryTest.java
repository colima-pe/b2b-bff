package com.colima.bff.repository;

import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.Store;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class})
@SpringBootTest
class UserRepositoryTest {

    @Autowired
    UserRepository users;

    @Test
    void findsOnlyActiveAccountsIgnoringCase() {
        assertThat(users.findActiveByEmail("MARIA@demo.test")).isPresent();
        assertThat(users.findActiveByEmail("baja@demo.test")).isEmpty();
    }

    @Test
    void findsOnlyTheStoresOfTheUser() {
        long pepito = users.findActiveByEmail("pepito@demo.test").orElseThrow().id();
        long maria = users.findActiveByEmail("maria@demo.test").orElseThrow().id();
        Store store = users.findActiveStores(pepito).getFirst();

        assertThat(users.findActiveStore(pepito, store.id())).contains(store);
        assertThat(users.findActiveStore(maria, store.id())).isEmpty();
    }
}
