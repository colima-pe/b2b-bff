package com.colima.bff.client;

import com.colima.bff.model.Brand;
import com.colima.bff.model.ProductPage;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

// All calls to b2b-pim, see its contracts/pim-catalog.yaml
@HttpExchange("/api/v1")
public interface PimClient {

    @GetExchange("/brands")
    List<Brand> brands();

    @GetExchange("/products")
    ProductPage products(
            @RequestParam long siteId,
            @RequestParam long storeId,
            @RequestParam(required = false) Long brandId,
            @RequestParam int page,
            @RequestParam int size);
}
