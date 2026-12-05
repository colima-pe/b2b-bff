package com.colima.bff.service;

import com.colima.bff.client.OmsClient;
import com.colima.bff.exception.OrderNotFoundException;
import com.colima.bff.exception.OrderRejectedException;
import com.colima.bff.exception.OrdersUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.CancelOrderRequest;
import com.colima.bff.model.ConfirmOrderRequest;
import com.colima.bff.model.ConfirmationResponse;
import com.colima.bff.model.CreateOrderRequest;
import com.colima.bff.model.Order;
import com.colima.bff.model.OrderCommand;
import com.colima.bff.model.OrderPage;
import com.colima.bff.model.OrderReply;
import com.colima.bff.model.Store;
import com.colima.bff.model.enums.Result;
import com.colima.bff.repository.UserRepository;
import org.springframework.kafka.KafkaException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class OrderService {

    private final OmsClient oms;
    private final UserRepository users;

    public OrderService(OmsClient oms, UserRepository users) {
        this.oms = oms;
        this.users = users;
    }

    public Order create(long userId, UUID idempotencyKey, CreateOrderRequest request) {
        Store store = store(userId, request.storeId());
        UUID sourceId = sourceId("create", userId, idempotencyKey);
        OrderReply reply = send(OrderCommand.Create.of(sourceId, Instant.now(), store, userId, request.lines()));
        return reply.order();
    }

    public ConfirmationResponse confirm(long userId, String orderId, UUID idempotencyKey, ConfirmOrderRequest request) {
        Store store = store(userId, request.storeId());
        UUID sourceId = sourceId("confirm:" + orderId, userId, idempotencyKey);
        OrderReply reply = send(OrderCommand.Confirm.of(sourceId, orderId, Instant.now(), store, userId,
                new OrderCommand.Payment(request.amount(), request.currency())));
        return new ConfirmationResponse(reply.confirmationId(), reply.order());
    }

    public Order cancel(long userId, String orderId, UUID idempotencyKey, CancelOrderRequest request) {
        Store store = store(userId, request.storeId());
        UUID sourceId = sourceId("cancel:" + orderId, userId, idempotencyKey);
        return send(OrderCommand.Cancel.of(sourceId, orderId, Instant.now(), store, userId)).order();
    }

    public OrderPage list(long userId, long storeId, int page, int size) {
        Store store = store(userId, storeId);
        return query(() -> oms.orders(store.id(), page, size));
    }

    public Order get(long userId, long storeId, String orderId) {
        Store store = store(userId, storeId);
        return query(() -> oms.order(orderId, store.id()));
    }

    private Store store(long userId, long storeId) {
        return users.findActiveStore(userId, storeId).orElseThrow(StoreAccessDeniedException::new);
    }

    // The same user retrying the same action gets the same operation id
    private static UUID sourceId(String action, long userId, UUID idempotencyKey) {
        String seed = action + ":" + userId + ":" + idempotencyKey;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private OrderReply send(OrderCommand command) {
        OrderReply reply;
        try {
            reply = oms.send(command);
        } catch (IllegalStateException | KafkaException e) {
            throw new OrdersUnavailableException(e);
        }
        if (reply.result() == Result.REJECTED) {
            if ("ORDER_NOT_FOUND".equals(reply.reason())) {
                throw new OrderNotFoundException();
            }
            throw new OrderRejectedException(reply.reason(), reply.orderId());
        }
        return reply;
    }

    private static <T> T query(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new OrderNotFoundException();
        } catch (RestClientException e) {
            throw new OrdersUnavailableException(e);
        }
    }
}
