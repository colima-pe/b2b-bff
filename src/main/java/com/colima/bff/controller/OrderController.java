package com.colima.bff.controller;

import com.colima.bff.model.CancelOrderRequest;
import com.colima.bff.model.ConfirmOrderRequest;
import com.colima.bff.model.ConfirmationResponse;
import com.colima.bff.model.CreateOrderRequest;
import com.colima.bff.model.Order;
import com.colima.bff.model.OrderPage;
import com.colima.bff.model.enums.OrderStatus;
import com.colima.bff.service.OrderService;
import com.colima.bff.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    private static final String ORDER_ID = "CRT\\.[A-Z]{2}\\.[0-9]{8}";

    private final OrderService orders;

    private final UserService users;

    OrderController(OrderService orders, UserService users) {
        this.orders = orders;
        this.users = users;
    }

    // 202 while the stock reservation is still being retried
    @PostMapping
    ResponseEntity<Order> create(
            @AuthenticationPrincipal Jwt user,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        Order order = orders.create(userId(user), idempotencyKey, request);
        HttpStatus status = order.status() == OrderStatus.PENDING ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(order);
    }

    @PostMapping("/{orderId}/confirmation")
    ConfirmationResponse confirm(
            @AuthenticationPrincipal Jwt user,
            @PathVariable @Pattern(regexp = ORDER_ID) String orderId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody ConfirmOrderRequest request) {
        return orders.confirm(userId(user), orderId, idempotencyKey, request);
    }

    @PostMapping("/{orderId}/cancellation")
    Order cancel(
            @AuthenticationPrincipal Jwt user,
            @PathVariable @Pattern(regexp = ORDER_ID) String orderId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody CancelOrderRequest request) {
        return orders.cancel(userId(user), orderId, idempotencyKey, request);
    }

    @GetMapping
    OrderPage list(
            @AuthenticationPrincipal Jwt user,
            @RequestParam @Min(1) long storeId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.list(userId(user), storeId, page, size);
    }

    @GetMapping("/{orderId}")
    Order get(
            @AuthenticationPrincipal Jwt user,
            @PathVariable @Pattern(regexp = ORDER_ID) String orderId,
            @RequestParam @Min(1) long storeId) {
        return orders.get(userId(user), storeId, orderId);
    }

    private long userId(Jwt user) {
        return users.activeUserId(user.getSubject());
    }
}
