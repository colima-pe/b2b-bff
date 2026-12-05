package com.colima.bff.client;

import com.colima.bff.model.Order;
import com.colima.bff.model.OrderPage;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

// HTTP part of OmsClient, see b2b-oms/contracts/oms-orders.yaml
@HttpExchange("/api/v1/orders")
public interface OmsQueryApi {

    @GetExchange
    OrderPage orders(@RequestParam long storeId, @RequestParam int page, @RequestParam int size);

    @GetExchange("/{orderId}")
    Order order(@PathVariable String orderId, @RequestParam long storeId);
}
