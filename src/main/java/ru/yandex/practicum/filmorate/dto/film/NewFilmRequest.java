package ru.yandex.practicum.filmorate.dto.film;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class NewFilmRequest {
    private String name;
    private String description;
    private LocalDate releaseDate;
    private Long duration;

    // id рейтинга (MPA)
    private Integer ratingIds;

    // список id жанров
    private List<Integer> genreIds;
}