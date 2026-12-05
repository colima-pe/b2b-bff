package com.colima.bff.service;

import com.colima.bff.client.OmsClient;
import com.colima.bff.exception.OrderRejectedException;
import com.colima.bff.exception.OrdersUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.CancelOrderRequest;
import com.colima.bff.model.CreateOrderRequest;
import com.colima.bff.model.OrderCommand;
import com.colima.bff.model.OrderReply;
import com.colima.bff.model.Store;
import com.colima.bff.model.enums.Result;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

class OrderServiceTest {

    private static final UUID KEY = UUID.randomUUID();
    private static final CreateOrderRequest REQUEST =
            new CreateOrderRequest(3, List.of(new CreateOrderRequest.Line(1, 10)));

    private final OmsClient oms = mock(OmsClient.class);
    private final UserRepository users = mock(UserRepository.class);
    private final OrderService service = new OrderService(oms, users);

    // Site and country come from the database, and a retry keeps its operation id
    @Test
    void sendsTheStoreDataWithAStableSourceId() {
        givenStore();
        given(oms.send(any())).willReturn(reply(Result.ACCEPTED, null));

        service.create(7, KEY, REQUEST);
        service.create(7, KEY, REQUEST);

        ArgumentCaptor<OrderCommand> sent = ArgumentCaptor.forClass(OrderCommand.class);
        then(oms).should(times(2)).send(sent.capture());
        OrderCommand.Create first = (OrderCommand.Create) sent.getAllValues().getFirst();
        assertThat(first.siteId()).isEqualTo(2);
        assertThat(first.countryCode()).isEqualTo("CO");
        assertThat(sent.getAllValues().getLast().sourceId()).isEqualTo(first.sourceId());
    }

    // A cancel is keyed by the order and keeps its operation id on retries
    @Test
    void sendsACancellation() {
        givenStore();
        given(oms.send(any())).willReturn(reply(Result.ACCEPTED, null));

        service.cancel(7, "CRT.CO.00000001", KEY, new CancelOrderRequest(3));
        service.cancel(7, "CRT.CO.00000001", KEY, new CancelOrderRequest(3));

        ArgumentCaptor<OrderCommand> sent = ArgumentCaptor.forClass(OrderCommand.class);
        then(oms).should(times(2)).send(sent.capture());
        OrderCommand.Cancel first = (OrderCommand.Cancel) sent.getAllValues().getFirst();
        assertThat(first.type()).isEqualTo("CANCEL_ORDER");
        assertThat(first.key()).isEqualTo("CRT.CO.00000001");
        assertThat(sent.getAllValues().getLast().sourceId()).isEqualTo(first.sourceId());
    }

    // A rejection keeps the reason given by oms
    @Test
    void reportsRejections() {
        givenStore();
        given(oms.send(any())).willReturn(reply(Result.REJECTED, "INSUFFICIENT_STOCK"));

        assertThatThrownBy(() -> service.create(7, KEY, REQUEST))
                .isInstanceOfSatisfying(OrderRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo("INSUFFICIENT_STOCK"));
    }

    // No reply means the orders are unavailable
    @Test
    void reportsAMissingReply() {
        givenStore();
        given(oms.send(any())).willThrow(new IllegalStateException("timeout"));

        assertThatThrownBy(() -> service.create(7, KEY, REQUEST)).isInstanceOf(OrdersUnavailableException.class);
    }

    // Nothing is sent for a store of another user
    @Test
    void forbidsForeignStores() {
        given(users.findActiveStore(7, 3)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(7, KEY, REQUEST)).isInstanceOf(StoreAccessDeniedException.class);

        then(oms).shouldHaveNoInteractions();
    }

    private void givenStore() {
        given(users.findActiveStore(7, 3)).willReturn(Optional.of(new Store(3, "Tienda", "Cali", 2, "CO")));
    }

    private static OrderReply reply(Result result, String reason) {
        return new OrderReply(UUID.randomUUID(), "CREATE_ORDER", "CRT.CO.00000001", null, result, reason, null);
    }
}
