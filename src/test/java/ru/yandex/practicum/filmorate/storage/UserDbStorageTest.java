package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JdbcTest
@AutoConfigureTestDatabase
@Import(UserDbStorage.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class UserDbStorageTest {
    private final UserDbStorage userStorage;

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName("Name " + login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return userStorage.add(user);
    }

    @Test
    void testAddAndGetById() {
        User created = newUser("first");

        assertThat(userStorage.getById(created.getId()))
                .isPresent()
                .hasValueSatisfying(user -> {
                    assertThat(user).hasFieldOrPropertyWithValue("id", created.getId());
                    assertThat(user).hasFieldOrPropertyWithValue("login", "first");
                    assertThat(user).hasFieldOrPropertyWithValue("email", "first@mail.ru");
                    assertThat(user).hasFieldOrPropertyWithValue("birthday", LocalDate.of(1990, 1, 1));
                });
    }

    @Test
    void testGetByIdUnknown() {
        assertThat(userStorage.getById(9999)).isEmpty();
    }

    @Test
    void testGetAll() {
        newUser("a");
        newUser("b");

        assertThat(userStorage.getAll()).hasSize(2);
    }

    @Test
    void testUpdate() {
        User created = newUser("old");
        created.setLogin("new");
        created.setName("New Name");
        userStorage.update(created);

        assertThat(userStorage.getById(created.getId()))
                .isPresent()
                .hasValueSatisfying(user -> {
                    assertThat(user).hasFieldOrPropertyWithValue("login", "new");
                    assertThat(user).hasFieldOrPropertyWithValue("name", "New Name");
                });
    }

    @Test
    void testDelete() {
        User created = newUser("todelete");
        userStorage.delete(created.getId());

        assertThat(userStorage.getById(created.getId())).isEmpty();
    }

    @Test
    void testDeleteUnknown() {
        assertThrows(NotFoundException.class, () -> userStorage.delete(9999));
    }

    @Test
    void testFriendshipIsOneWay() {
        User user = newUser("user");
        User friend = newUser("friend");
        userStorage.addFriend(user.getId(), friend.getId());

        assertThat(userStorage.getFriends(user.getId())).extracting(User::getId).containsExactly(friend.getId());
        assertThat(userStorage.getFriends(friend.getId())).isEmpty();
    }

    @Test
    void testAddFriendTwice() {
        User user = newUser("user");
        User friend = newUser("friend");
        userStorage.addFriend(user.getId(), friend.getId());
        userStorage.addFriend(user.getId(), friend.getId());

        assertThat(userStorage.getFriends(user.getId())).hasSize(1);
    }

    @Test
    void testRemoveFriend() {
        User user = newUser("user");
        User friend = newUser("friend");
        userStorage.addFriend(user.getId(), friend.getId());
        userStorage.removeFriend(user.getId(), friend.getId());

        assertThat(userStorage.getFriends(user.getId())).isEmpty();
    }

    @Test
    void testCommonFriends() {
        User user = newUser("user");
        User other = newUser("other");
        User common = newUser("common");
        User onlyUser = newUser("onlyuser");
        userStorage.addFriend(user.getId(), common.getId());
        userStorage.addFriend(other.getId(), common.getId());
        userStorage.addFriend(user.getId(), onlyUser.getId());

        assertThat(userStorage.getCommonFriends(user.getId(), other.getId()))
                .extracting(User::getId)
                .containsExactly(common.getId());
    }
}
