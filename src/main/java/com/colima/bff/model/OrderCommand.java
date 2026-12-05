package com.colima.bff.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Messages of b2b-oms/contracts/oms-order-commands.yaml
public sealed interface OrderCommand {

    UUID sourceId();

    // Kafka key of the message
    String key();

    record Create(int schemaVersion, String type, UUID sourceId, Instant occurredAt, String sender,
                  String countryCode, long storeId, long siteId, long userId,
                  List<CreateOrderRequest.Line> lines) implements OrderCommand {

        public static Create of(UUID sourceId, Instant now, Store store, long userId,
                                List<CreateOrderRequest.Line> lines) {
            return new Create(1, "CREATE_ORDER", sourceId, now, "b2b-bff", store.countryCode(), store.id(),
                    store.siteId(), userId, lines);
        }

        @Override
        public String key() {
            return sourceId.toString();
        }
    }

    record Confirm(int schemaVersion, String type, UUID sourceId, String orderId, Instant occurredAt, String sender,
                   String countryCode, long storeId, long siteId, long userId, Payment payment)
            implements OrderCommand {

        public static Confirm of(UUID sourceId, String orderId, Instant now, Store store, long userId, Payment payment) {
            return new Confirm(1, "CONFIRM_ORDER", sourceId, orderId, now, "b2b-bff", store.countryCode(), store.id(),
                    store.siteId(), userId, payment);
        }

        @Override
        public String key() {
            return orderId;
        }
    }

    record Cancel(int schemaVersion, String type, UUID sourceId, String orderId, Instant occurredAt, String sender,
                  String countryCode, long storeId, long siteId, long userId) implements OrderCommand {

        public static Cancel of(UUID sourceId, String orderId, Instant now, Store store, long userId) {
            return new Cancel(1, "CANCEL_ORDER", sourceId, orderId, now, "b2b-bff", store.countryCode(), store.id(),
                    store.siteId(), userId);
        }

        @Override
        public String key() {
            return orderId;
        }
    }

    record Payment(BigDecimal amount, String currency) {
    }
}
