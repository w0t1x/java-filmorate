package ru.yandex.practicum.filmorate.storage.user;

import ru.yandex.practicum.filmorate.model.user.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserStorage {
    Collection<User> getUser();

    User newUser(User user);

    User createUser(User newData);

    Optional<User> findById(Long id);

    void addFriend(Long userId, Long friendId);

    void deleteFriend(Long userId, Long friendId);

    Collection<User> getFriendsList(Long userId);

    List<User> getCommonFriends(Long userId, Long otherId);
}