package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Collection;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserStorage userStorage;

    public Collection<User> findAll() {
        return userStorage.getAll();
    }

    public User create(User user) {
        return userStorage.add(user);
    }

    public User update(User user) {
        getById(user.getId());
        return userStorage.update(user);
    }

    public User getById(long id) {
        return userStorage.getById(id).orElseThrow(() -> {
            log.warn("Пользователь с id = {} не найден", id);
            return new NotFoundException("Пользователь с id = " + id + " не найден");
        });
    }

    public void addFriend(long id, long friendId) {
        checkDifferent(id, friendId);
        getById(id);
        getById(friendId);
        userStorage.addFriend(id, friendId);
        log.info("Пользователь {} добавил в друзья пользователя {}", id, friendId);
    }

    public void removeFriend(long id, long friendId) {
        checkDifferent(id, friendId);
        getById(id);
        getById(friendId);
        userStorage.removeFriend(id, friendId);
        log.info("Пользователь {} удалил из друзей пользователя {}", id, friendId);
    }

    public List<User> getFriends(long id) {
        getById(id);
        return userStorage.getFriends(id);
    }

    public List<User> getCommonFriends(long id, long otherId) {
        checkDifferent(id, otherId);
        getById(id);
        getById(otherId);
        return userStorage.getCommonFriends(id, otherId);
    }

    private void checkDifferent(long id, long otherId) {
        if (id == otherId) {
            log.warn("Передан один и тот же пользователь: {}", id);
            throw new ValidationException("Должны быть указаны разные пользователи");
        }
    }
}