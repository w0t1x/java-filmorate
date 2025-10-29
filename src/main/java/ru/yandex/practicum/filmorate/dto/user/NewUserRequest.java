package ru.yandex.practicum.filmorate.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class NewUserRequest {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    private String email;
    private String login;
    private String name;
    private LocalDate birthday;

    // список id друзей. Отдаём только на чтение.
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Set<Long> friends;
}