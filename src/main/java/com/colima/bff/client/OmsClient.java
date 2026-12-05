package com.colima.bff.client;

import com.colima.bff.model.Order;
import com.colima.bff.model.OrderCommand;
import com.colima.bff.model.OrderPage;
import com.colima.bff.model.OrderReply;

// All calls to b2b-oms: commands by Kafka, queries by HTTP
public interface OmsClient {

    // Publishes the command and waits for the reply of oms
    OrderReply send(OrderCommand command);

    OrderPage orders(long storeId, int page, int size);

    Order order(String orderId, long storeId);
}
