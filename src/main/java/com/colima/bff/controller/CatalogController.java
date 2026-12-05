package com.colima.bff.controller;

import com.colima.bff.model.Brand;
import com.colima.bff.model.ProductPage;
import com.colima.bff.service.CatalogService;
import com.colima.bff.service.UserService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
class CatalogController {

    private final CatalogService catalog;

    private final UserService users;

    CatalogController(CatalogService catalog, UserService users) {
        this.catalog = catalog;
        this.users = users;
    }

    @GetMapping("/brands")
    List<Brand> brands() {
        return catalog.listBrands();
    }

    @GetMapping("/products")
    ProductPage products(
            @AuthenticationPrincipal Jwt user,
            @RequestParam @Min(1) long storeId,
            @RequestParam(required = false) @Min(1) Long brandId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return catalog.listProducts(users.activeUserId(user.getSubject()), storeId, brandId, page, size);
    }
}
