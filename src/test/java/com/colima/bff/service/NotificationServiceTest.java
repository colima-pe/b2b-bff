package com.colima.bff.service;

import com.colima.bff.client.CctClient;
import com.colima.bff.exception.NotificationNotFoundException;
import com.colima.bff.exception.NotificationsUnavailableException;
import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.model.NotificationPage;
import com.colima.bff.model.Store;
import com.colima.bff.model.UnreadCount;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

class NotificationServiceTest {

    private final CctClient cct = mock(CctClient.class);
    private final UserRepository users = mock(UserRepository.class);
    private final NotificationService service = new NotificationService(cct, users);

    // The user id sent to cct is the signed in one
    @Test
    void asksForTheNotificationsOfTheUser() {
        NotificationPage expected = new NotificationPage(List.of(), 0, 20, 0, 0, 0);
        givenStore();
        given(cct.notifications(3, 7, 0, 20)).willReturn(expected);
        given(cct.unread(3, 7)).willReturn(new UnreadCount(4));

        NotificationPage page = service.list(7, 3, 0, 20);
        UnreadCount unread = service.unread(7, 3);

        assertThat(page).isEqualTo(expected);
        assertThat(unread.unread()).isEqualTo(4);
    }

    // Read marks are passed on with the same user
    @Test
    void marksNotificationsAsRead() {
        givenStore();

        service.markRead(7, 3, 11);
        service.markAllRead(7, 3);

        then(cct).should().markRead(11, 3, 7);
        then(cct).should().markAllRead(3, 7);
    }

    // A store of another user never reaches cct
    @Test
    void deniesAStoreTheUserDoesNotManage() {
        given(users.findActiveStore(7, 3)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.unread(7, 3)).isInstanceOf(StoreAccessDeniedException.class);

        then(cct).shouldHaveNoInteractions();
    }

    // A missing notification and a failing cct are told apart
    @Test
    void translatesTheErrorsOfCct() {
        givenStore();
        willThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "", HttpHeaders.EMPTY, null, null))
                .given(cct).markRead(11, 3, 7);
        given(cct.unread(3, 7)).willThrow(new RestClientException("down"));

        assertThatThrownBy(() -> service.markRead(7, 3, 11)).isInstanceOf(NotificationNotFoundException.class);
        assertThatThrownBy(() -> service.unread(7, 3)).isInstanceOf(NotificationsUnavailableException.class);
    }

    private void givenStore() {
        given(users.findActiveStore(7, 3)).willReturn(Optional.of(new Store(3, "Store", "Lima", 1, "PE")));
    }
}
