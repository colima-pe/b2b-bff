package com.colima.bff.service;

import com.colima.bff.client.PimClient;
import com.colima.bff.exception.CatalogUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.Brand;
import com.colima.bff.model.ProductPage;
import com.colima.bff.model.Store;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

class CatalogServiceTest {

    private final PimClient pim = mock(PimClient.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CatalogService service = new CatalogService(pim, users);

    // The site sent to pim comes from the user's store
    @Test
    void asksForTheSiteOfTheStore() {
        ProductPage expected = new ProductPage(List.of(), 0, 20, 0, 0);
        given(users.findActiveStore(1, 15)).willReturn(Optional.of(new Store(15, "Store", "Lima", 7, "PE")));
        given(pim.products(7, 15, null, 0, 20)).willReturn(expected);

        ProductPage page = service.listProducts(1, 15, null, 0, 20);

        assertThat(page).isEqualTo(expected);
    }

    // A store of another user never reaches pim
    @Test
    void deniesAStoreTheUserDoesNotManage() {
        given(users.findActiveStore(1, 15)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.listProducts(1, 15, null, 0, 20))
                .isInstanceOf(StoreAccessDeniedException.class);

        then(pim).shouldHaveNoInteractions();
    }

    // Brands are passed through from pim
    @Test
    void listsTheBrandsOfPim() {
        List<Brand> brands = List.of(new Brand(1, "Cumbre"));
        given(pim.brands()).willReturn(brands);

        List<Brand> result = service.listBrands();

        assertThat(result).isEqualTo(brands);
    }

    // A failing pim is reported as an unavailable catalog
    @Test
    void reportsPimErrorsAsUnavailable() {
        given(pim.brands()).willThrow(new RestClientException("down"));

        assertThatThrownBy(service::listBrands).isInstanceOf(CatalogUnavailableException.class);
    }
}
