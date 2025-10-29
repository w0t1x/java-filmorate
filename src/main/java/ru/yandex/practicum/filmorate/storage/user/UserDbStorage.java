package ru.yandex.practicum.filmorate.storage.user;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dal.mappers.UserRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.user.User;
import ru.yandex.practicum.filmorate.model.user.UserFriendship;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;

@Repository
@Qualifier("userDbStorage")
@RequiredArgsConstructor
public class UserDbStorage implements UserStorage {

    private final JdbcTemplate jdbc;
    private final UserRowMapper userRowMapper = new UserRowMapper();

    @Override
    public Collection<User> getUser() {
        String sql = """
                    SELECT user_id, email, login, name, birthday
                    FROM users
                """;

        List<User> users = jdbc.query(sql, userRowMapper);
        for (User u : users) {
            u.setFriends(getFriendsIds(u.getId()));
        }
        return users;
    }

    @Override
    public User newUser(User user) {
        String sql = """
                    INSERT INTO users (email, login, name, birthday)
                    VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getLogin());
            ps.setString(3,
                    (user.getName() == null || user.getName().isBlank())
                            ? user.getLogin()
                            : user.getName()
            );
            ps.setDate(4, Date.valueOf(user.getBirthday()));
            return ps;
        }, keyHolder);

        Long newId = keyHolder.getKeyAs(Long.class);
        user.setId(newId);
        user.setFriends(getFriendsIds(newId));
        return user;
    }

    @Override
    public User createUser(User newData) {
        String sql = """
                    UPDATE users
                    SET email = ?, login = ?, name = ?, birthday = ?
                    WHERE user_id = ?
                """;

        int updated = jdbc.update(sql,
                newData.getEmail(),
                newData.getLogin(),
                (newData.getName() == null || newData.getName().isBlank())
                        ? newData.getLogin()
                        : newData.getName(),
                Date.valueOf(newData.getBirthday()),
                newData.getId()
        );

        if (updated == 0) {
            throw new NotFoundException("Пользователь с id=" + newData.getId() + " не найден");
        }

        newData.setFriends(getFriendsIds(newData.getId()));
        return newData;
    }

    @Override
    public Optional<User> findById(Long id) {
        String sql = """
                    SELECT user_id, email, login, name, birthday
                    FROM users
                    WHERE user_id = ?
                """;

        List<User> found = jdbc.query(sql, userRowMapper, id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        User u = found.getFirst();
        u.setFriends(getFriendsIds(u.getId()));
        return Optional.of(u);
    }

    @Override
    public void addFriend(Long userId, Long friendId) {
        requireUserExists(userId);
        requireUserExists(friendId);

        // Проверяем, а не добавил ли уже friendId -> userId?
        String checkReverseSql = """
                    SELECT friendship
                    FROM friendships
                    WHERE user_id = ? AND friend_id = ?
                """;

        List<String> reverseStatus = jdbc.queryForList(
                checkReverseSql,
                String.class,
                friendId, userId
        );

        if (reverseStatus.isEmpty()) {
            // ещё нет записи обратной дружбы:
            // userId -> friendId становится 'unconfirmed'
            String insertSql = """
                        MERGE INTO friendships (user_id, friend_id, friendship)
                        KEY (user_id, friend_id)
                        VALUES (?, ?, ?)
                    """;
            jdbc.update(insertSql, userId, friendId, UserFriendship.unconfirmed.name());
        } else {
            // есть обратная запись, значит теперь подтверждаем
            String confirmSqlUpdateReverse = """
                        UPDATE friendships
                        SET friendship = ?
                        WHERE user_id = ? AND friend_id = ?
                    """;
            jdbc.update(confirmSqlUpdateReverse,
                    UserFriendship.confirmed.name(),
                    friendId, userId
            );

            String confirmSqlUpsertDirect = """
                        MERGE INTO friendships (user_id, friend_id, friendship)
                        KEY (user_id, friend_id)
                        VALUES (?, ?, ?)
                    """;
            jdbc.update(confirmSqlUpsertDirect,
                    userId, friendId, UserFriendship.confirmed.name()
            );
        }
    }

    @Override
    public void deleteFriend(Long userId, Long friendId) {
        // удаляем связь userId -> friendId
        String delSql = """
                    DELETE FROM friendships
                    WHERE user_id = ? AND friend_id = ?
                """;
        jdbc.update(delSql, userId, friendId);

        // если у друга была confirmed, понижаем обратно до unconfirmed
        String downgradeSql = """
                    UPDATE friendships
                    SET friendship = ?
                    WHERE user_id = ? AND friend_id = ? AND friendship = ?
                """;
        jdbc.update(downgradeSql,
                UserFriendship.unconfirmed.name(),
                friendId, userId,
                UserFriendship.confirmed.name()
        );
    }

    @Override
    public Collection<User> getFriendsList(Long userId) {
        String sql = """
                    SELECT u.user_id, u.email, u.login, u.name, u.birthday
                    FROM friendships f
                    JOIN users u ON u.user_id = f.friend_id
                    WHERE f.user_id = ?
                """;

        List<User> friends = jdbc.query(sql, userRowMapper, userId);
        for (User f : friends) {
            f.setFriends(getFriendsIds(f.getId()));
        }
        return friends;
    }

    @Override
    public List<User> getCommonFriends(Long userId, Long otherId) {
        String sql = """
                    SELECT u.user_id, u.email, u.login, u.name, u.birthday
                    FROM friendships f1
                    JOIN friendships f2 ON f1.friend_id = f2.friend_id
                    JOIN users u ON u.user_id = f1.friend_id
                    WHERE f1.user_id = ? AND f2.user_id = ?
                """;

        List<User> commons = jdbc.query(sql, userRowMapper, userId, otherId);
        for (User u : commons) {
            u.setFriends(getFriendsIds(u.getId()));
        }
        return commons;
    }

    private Set<Long> getFriendsIds(Long userId) {
        String sql = """
                    SELECT friend_id
                    FROM friendships
                    WHERE user_id = ?
                """;
        return new LinkedHashSet<>(jdbc.queryForList(sql, Long.class, userId));
    }

    private void requireUserExists(Long userId) {
        if (findById(userId).isEmpty()) {
            throw new NotFoundException("Пользователь с id=" + userId + " не найден");
        }
    }
}
