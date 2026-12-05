package com.colima.bff.client;

import com.colima.bff.model.Order;
import com.colima.bff.model.OrderCommand;
import com.colima.bff.model.OrderPage;
import com.colima.bff.model.OrderReply;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.concurrent.ExecutionException;

public class DefaultOmsClient implements OmsClient {

    private final ReplyingKafkaTemplate<String, String, String> kafka;
    private final OmsQueryApi queries;
    private final JsonMapper json;
    private final String commandTopic;
    private final Duration replyTimeout;

    public DefaultOmsClient(ReplyingKafkaTemplate<String, String, String> kafka, OmsQueryApi queries, JsonMapper json,
                            String commandTopic, Duration replyTimeout) {
        this.kafka = kafka;
        this.queries = queries;
        this.json = json;
        this.commandTopic = commandTopic;
        this.replyTimeout = replyTimeout;
    }

    @Override
    public OrderReply send(OrderCommand command) {
        try {
            // A reply published before the consumer is assigned would be lost
            if (!kafka.waitForAssignment(replyTimeout)) {
                throw new IllegalStateException("The reply consumer is not ready");
            }
            ProducerRecord<String, String> record =
                    new ProducerRecord<>(commandTopic, command.key(), json.writeValueAsString(command));
            String reply = kafka.sendAndReceive(record, replyTimeout).get().value();
            return json.readValue(reply, OrderReply.class);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for b2b-oms", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("No reply from b2b-oms", e.getCause());
        }
    }

    @Override
    public OrderPage orders(long storeId, int page, int size) {
        return queries.orders(storeId, page, size);
    }

    @Override
    public Order order(String orderId, long storeId) {
        return queries.order(orderId, storeId);
    }
}
