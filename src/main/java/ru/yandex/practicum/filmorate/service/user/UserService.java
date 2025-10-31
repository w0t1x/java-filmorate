package ru.yandex.practicum.filmorate.service.user;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.user.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements UserConverter {
    @Qualifier("userDbStorage")
    private final UserStorage userStorage;

    public User findUser(Long id) {
        return userStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + id + " не найден"));
    }

    public void addFriend(Long userId, Long friendId) {
        findUser(userId);
        findUser(friendId);

        userStorage.addFriend(userId, friendId);
    }

    public void deleteFriend(Long userId, Long friendId) {
        findUser(userId);
        findUser(friendId);
        userStorage.deleteFriend(userId, friendId);
    }


    public Collection<User> getFriends(Long userId) {
        findUser(userId);

        return userStorage.getFriendsList(userId);
    }

    public List<User> getCommonFriends(Long userId, Long otherId) {
        findUser(userId);
        findUser(otherId);

        return userStorage.getCommonFriends(userId, otherId);
    }
}
