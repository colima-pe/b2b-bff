package com.colima.bff;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Stands in for b2b-oms: the quantity of the first line chooses the answer
@TestConfiguration(proxyBeanMethods = false)
public class TestOms {

    public static final String ORDER_ID = "CRT.PE.00000001";

    public static final String ORDER = """
            {"orderId":"CRT.PE.00000001","sourceId":"3f1c2a9e-5b7d-4c11-9a2e-1d0f6b8c4e21","storeId":1,"siteId":2,
             "countryCode":"PE","status":"%s","currency":"PEN","total":295.00,
             "lines":[{"productId":1,"sku":"CEM-001","name":"Cemento","quantity":10,"unitPrice":29.50,"lineTotal":295.00}],
             "createdAt":"2026-12-04T15:00:00Z","expiresAt":"2026-12-04T15:15:00Z","confirmedAt":null,
             "cancelledAt":null,"cancellationReason":null,"rejectionReason":null,"confirmation":null}
            """;

    @Bean
    NewTopic commands() {
        return new NewTopic("oms.order-commands", 1, (short) 1);
    }

    @Bean
    NewTopic replies() {
        return new NewTopic("oms.order-replies", 1, (short) 1);
    }

    @Bean
    FakeOms fakeOms(JsonMapper json, ReplyingKafkaTemplate<String, String, String> kafka) {
        return new FakeOms(json, kafka);
    }

    public static class FakeOms {

        public final List<JsonNode> received = new CopyOnWriteArrayList<>();
        public final List<String> replied = new CopyOnWriteArrayList<>();
        private final JsonMapper json;
        private final ReplyingKafkaTemplate<String, String, String> kafka;

        FakeOms(JsonMapper json, ReplyingKafkaTemplate<String, String, String> kafka) {
            this.json = json;
            this.kafka = kafka;
        }

        @KafkaListener(topics = "oms.order-commands", groupId = "fake-oms",
                properties = "auto.offset.reset=earliest")
        public void receive(ConsumerRecord<String, String> record) {
            String reply = answer(record.value());
            if (reply != null) {
                replied.add(reply);
                ProducerRecord<String, String> response = new ProducerRecord<>("oms.order-replies", reply);
                response.headers().add(record.headers().lastHeader(KafkaHeaders.CORRELATION_ID));
                kafka.send(response);
            }
        }

        private String answer(String payload) {
            JsonNode command = json.readTree(payload);
            received.add(command);
            if ("CANCEL_ORDER".equals(command.path("type").asString())) {
                return cancellation(command);
            }
            boolean create = "CREATE_ORDER".equals(command.path("type").asString());
            int choice = create ? command.path("lines").path(0).path("quantity").asInt()
                    : command.path("payment").path("amount").asInt();
            return switch (choice) {
                case 99 -> null;                                             // never answers
                case 98 -> reply(command, "REJECTED", "ORDER_NOT_FOUND", "null");
                case 97 -> reply(command, "REJECTED", create ? "INSUFFICIENT_STOCK" : "AMOUNT_MISMATCH", "null");
                case 96 -> reply(command, "ACCEPTED", null, ORDER.formatted("PENDING"));
                default -> reply(command, "ACCEPTED", null, ORDER.formatted(create ? "CREATED" : "CONFIRMED"));
            };
        }

        // The order id chooses the answer of a cancellation
        private static String cancellation(JsonNode command) {
            String orderId = command.path("orderId").asString();
            String reason = orderId.endsWith("97") ? "INVALID_STATE"
                    : orderId.endsWith("98") ? "ORDER_NOT_FOUND" : null;
            return reply(command, reason == null ? "ACCEPTED" : "REJECTED", reason,
                    reason == null ? ORDER.formatted("CANCELLED") : "null")
                    .replace("\"CNF.PE.00000001\"", "null");
        }

        private static String reply(JsonNode command, String result, String reason, String order) {
            return """
                    {"sourceId":"%s","type":"%s","orderId":"%s","confirmationId":"CNF.PE.00000001",
                     "result":"%s","reason":%s,"order":%s}
                    """.formatted(command.path("sourceId").asString(), command.path("type").asString(), ORDER_ID,
                    result, reason == null ? "null" : "\"" + reason + "\"", order);
        }
    }
}
