package ru.yandex.practicum.filmorate.model.film;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.Data;
import ru.yandex.practicum.filmorate.inteface.ReleaseDate;
import ru.yandex.practicum.filmorate.inteface.UniqueFilmName;
import ru.yandex.practicum.filmorate.model.genre.Genres;
import ru.yandex.practicum.filmorate.model.rating.Rating;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
@UniqueFilmName
public class Film {
    private Long id;

    @NotBlank(message = "Название фильма не может быть пустым")
    private String name;

    @Size(max = 200, message = "Описание не может превышать 200 символов")
    private String description;

    @NotNull(message = "Дата релиза должна быть указана")
    @PastOrPresent(message = "Дата релиза не может быть в будущем")
    @ReleaseDate
    private LocalDate releaseDate;

    @Positive(message = "Продолжительность фильма должна быть положительной")
    private Long duration;

    @JsonProperty("mpa")
    private Rating rating;

    private Set<Long> likes = new HashSet<>();

    // Жанры (уникальные, в порядке добавления)
    private Set<Genres> genres = new LinkedHashSet<>();
}