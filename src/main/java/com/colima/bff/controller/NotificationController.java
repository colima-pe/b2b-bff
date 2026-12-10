package com.colima.bff.controller;

import com.colima.bff.model.NotificationPage;
import com.colima.bff.model.UnreadCount;
import com.colima.bff.service.NotificationService;
import com.colima.bff.service.UserService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    private final NotificationService notifications;
    private final UserService users;

    NotificationController(NotificationService notifications, UserService users) {
        this.notifications = notifications;
        this.users = users;
    }

    @GetMapping
    NotificationPage list(
            @AuthenticationPrincipal Jwt user,
            @RequestParam @Min(1) long storeId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notifications.list(userId(user), storeId, page, size);
    }

    @GetMapping("/unread-count")
    UnreadCount unread(@AuthenticationPrincipal Jwt user, @RequestParam @Min(1) long storeId) {
        return notifications.unread(userId(user), storeId);
    }

    @PutMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(
            @AuthenticationPrincipal Jwt user,
            @PathVariable @Min(1) long notificationId,
            @RequestParam @Min(1) long storeId) {
        notifications.markRead(userId(user), storeId, notificationId);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllRead(@AuthenticationPrincipal Jwt user, @RequestParam @Min(1) long storeId) {
        notifications.markAllRead(userId(user), storeId);
    }

    private long userId(Jwt user) {
        return users.activeUserId(user.getSubject());
    }
}
