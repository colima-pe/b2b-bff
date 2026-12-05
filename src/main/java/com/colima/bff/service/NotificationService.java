package com.colima.bff.service;

import com.colima.bff.client.CctClient;
import com.colima.bff.exception.NotificationNotFoundException;
import com.colima.bff.exception.NotificationsUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.NotificationPage;
import com.colima.bff.model.UnreadCount;
import com.colima.bff.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

@Service
public class NotificationService {

    private final CctClient cct;
    private final UserRepository users;

    public NotificationService(CctClient cct, UserRepository users) {
        this.cct = cct;
        this.users = users;
    }

    public NotificationPage list(long userId, long storeId, int page, int size) {
        requireStore(userId, storeId);
        return call(() -> cct.notifications(storeId, userId, page, size));
    }

    public UnreadCount unread(long userId, long storeId) {
        requireStore(userId, storeId);
        return call(() -> cct.unread(storeId, userId));
    }

    public void markRead(long userId, long storeId, long notificationId) {
        requireStore(userId, storeId);
        call(() -> {
            cct.markRead(notificationId, storeId, userId);
            return null;
        });
    }

    public void markAllRead(long userId, long storeId) {
        requireStore(userId, storeId);
        call(() -> {
            cct.markAllRead(storeId, userId);
            return null;
        });
    }

    // cct trusts the bff, so the store is checked here
    private void requireStore(long userId, long storeId) {
        users.findActiveStore(userId, storeId).orElseThrow(StoreAccessDeniedException::new);
    }

    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotificationNotFoundException();
        } catch (RestClientException e) {
            throw new NotificationsUnavailableException(e);
        }
    }
}
