package com.colima.bff.client;

import com.colima.bff.model.NotificationPage;
import com.colima.bff.model.UnreadCount;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;

// All calls to b2b-cct, see its contracts/cct-notifications.yaml
@HttpExchange("/api/v1/notifications")
public interface CctClient {

    @GetExchange
    NotificationPage notifications(
            @RequestParam long storeId, @RequestParam long userId, @RequestParam int page, @RequestParam int size);

    @GetExchange("/unread-count")
    UnreadCount unread(@RequestParam long storeId, @RequestParam long userId);

    @PutExchange("/{notificationId}/read")
    void markRead(@PathVariable long notificationId, @RequestParam long storeId, @RequestParam long userId);

    @PostExchange("/read-all")
    void markAllRead(@RequestParam long storeId, @RequestParam long userId);
}
