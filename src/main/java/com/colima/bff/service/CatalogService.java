package com.colima.bff.service;

import com.colima.bff.client.PimClient;
import com.colima.bff.exception.CatalogUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.Brand;
import com.colima.bff.model.ProductPage;
import com.colima.bff.model.Store;
import com.colima.bff.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

@Service
public class CatalogService {

    private final PimClient pim;
    private final UserRepository users;

    public CatalogService(PimClient pim, UserRepository users) {
        this.pim = pim;
        this.users = users;
    }

    public List<Brand> listBrands() {
        return call(pim::brands);
    }

    public ProductPage listProducts(long userId, long storeId, Long brandId, int page, int size) {
        // The database decides access and the site, not the request
        Store store = users.findActiveStore(userId, storeId).orElseThrow(StoreAccessDeniedException::new);
        return call(() -> pim.products(store.siteId(), store.id(), brandId, page, size));
    }

    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException e) {
            throw new CatalogUnavailableException(e);
        }
    }
}
