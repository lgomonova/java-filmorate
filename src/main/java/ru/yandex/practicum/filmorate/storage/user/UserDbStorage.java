package ru.yandex.practicum.filmorate.storage.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserDbStorage implements UserStorage {
    private static final String SELECT_USERS = "SELECT u.id, u.email, u.login, u.name, u.birthday FROM users u";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public User add(User user) {
        String sql = "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getLogin());
            ps.setString(3, user.getName());
            if (user.getBirthday() == null) {
                ps.setNull(4, Types.DATE);
            } else {
                ps.setDate(4, Date.valueOf(user.getBirthday()));
            }
            return ps;
        }, keyHolder);
        user.setId(keyHolder.getKey().longValue());
        log.info("Создан пользователь с id = {}", user.getId());
        return user;
    }

    @Override
    public User update(User user) {
        String sql = "UPDATE users SET email = ?, login = ?, name = ?, birthday = ? WHERE id = ?";
        Date birthday = user.getBirthday() == null ? null : Date.valueOf(user.getBirthday());
        jdbcTemplate.update(sql, user.getEmail(), user.getLogin(), user.getName(), birthday, user.getId());
        log.info("Обновлён пользователь с id = {}", user.getId());
        return user;
    }

    @Override
    public void delete(long id) {
        if (jdbcTemplate.update("DELETE FROM users WHERE id = ?", id) == 0) {
            log.warn("Пользователь с id = {} не найден", id);
            throw new NotFoundException("Пользователь с id = " + id + " не найден");
        }
        log.info("Удалён пользователь с id = {}", id);
    }

    @Override
    public Collection<User> getAll() {
        return jdbcTemplate.query(SELECT_USERS + " ORDER BY u.id", this::mapUser);
    }

    @Override
    public Optional<User> getById(long id) {
        return jdbcTemplate.query(SELECT_USERS + " WHERE u.id = ?", this::mapUser, id).stream().findFirst();
    }

    @Override
    public void addFriend(long userId, long friendId) {
        jdbcTemplate.update("MERGE INTO friends (user_id, friend_id) KEY (user_id, friend_id) VALUES (?, ?)",
                userId, friendId);
    }

    @Override
    public void removeFriend(long userId, long friendId) {
        jdbcTemplate.update("DELETE FROM friends WHERE user_id = ? AND friend_id = ?", userId, friendId);
    }

    @Override
    public List<User> getFriends(long userId) {
        String sql = SELECT_USERS + " JOIN friends f ON f.friend_id = u.id WHERE f.user_id = ? ORDER BY u.id";
        return jdbcTemplate.query(sql, this::mapUser, userId);
    }

    @Override
    public List<User> getCommonFriends(long userId, long otherId) {
        String sql = SELECT_USERS
                + " JOIN friends f1 ON f1.friend_id = u.id AND f1.user_id = ?"
                + " JOIN friends f2 ON f2.friend_id = u.id AND f2.user_id = ?"
                + " ORDER BY u.id";
        return jdbcTemplate.query(sql, this::mapUser, userId, otherId);
    }

    private User mapUser(ResultSet rs, int rowNum) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setEmail(rs.getString("email"));
        user.setLogin(rs.getString("login"));
        user.setName(rs.getString("name"));
        Date birthday = rs.getDate("birthday");
        if (birthday != null) {
            user.setBirthday(birthday.toLocalDate());
        }
        return user;
    }
}
