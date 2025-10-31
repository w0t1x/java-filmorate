package ru.yandex.practicum.filmorate.model.friend;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.yandex.practicum.filmorate.model.user.UserFriendship;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Friends {
    private Long userId;
    private Long friendId;
    private UserFriendship friendship;
}
