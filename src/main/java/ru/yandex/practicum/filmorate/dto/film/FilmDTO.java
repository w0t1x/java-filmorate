package ru.yandex.practicum.filmorate.dto.film;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import ru.yandex.practicum.filmorate.dto.genre.GenresDTO;
import ru.yandex.practicum.filmorate.dto.rating.RatingDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Data
public class FilmDTO {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    private String name;
    private String description;
    private LocalDate releaseDate;
    private Long duration;

    // Полный объект рейтинга (id + name)
    private RatingDTO rating;

    // Полный объект жанров (id + name)
    private List<GenresDTO> genres;

    // id пользователей, лайкнувших фильм
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Set<Long> likes;
}