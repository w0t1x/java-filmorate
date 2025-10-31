package ru.yandex.practicum.filmorate.storage.film;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dal.mappers.FilmRowMapper;
import ru.yandex.practicum.filmorate.dal.mappers.GenreRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.genre.Genres;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;

@Repository
@Qualifier("filmDbStorage")
@RequiredArgsConstructor
public class FilmDbStorage implements FilmStorage {

    private final JdbcTemplate jdbc;
    private final FilmRowMapper filmRowMapper = new FilmRowMapper();
    private final GenreRowMapper genreRowMapper = new GenreRowMapper();

    @Override
    public Collection<Film> getFilm() {
        String sql = """
                    SELECT f.film_id,
                           f.name,
                           f.description,
                           f.release_date,
                           f.duration,
                           f.rating_id,
                           r.rating AS rating_name
                    FROM films f
                    LEFT JOIN ratings r ON f.rating_id = r.rating_id
                """;

        List<Film> films = jdbc.query(sql, filmRowMapper);
        films.forEach(this::loadGenresAndLikes);
        return films;
    }

    @Override
    public Optional<Film> findById(Long id) {
        String sql = """
                    SELECT f.film_id,
                           f.name,
                           f.description,
                           f.release_date,
                           f.duration,
                           f.rating_id,
                           r.rating AS rating_name
                    FROM films f
                    LEFT JOIN ratings r ON f.rating_id = r.rating_id
                    WHERE f.film_id = ?
                """;

        List<Film> list = jdbc.query(sql, filmRowMapper, id);
        if (list.isEmpty()) {
            return Optional.empty();
        }
        Film film = list.getFirst();
        loadGenresAndLikes(film);
        return Optional.of(film);
    }

    @Override
    public Film newFilm(Film film) {
        // 404 если MPA не существует
        if (film.getRating() != null && !ratingExists(film.getRating().getId())) {
            throw new NotFoundException("MPA с id=" + film.getRating().getId() + " не найден");
        }
        // 404 если любой жанр не существует
        if (film.getGenres() != null) {
            for (Genres g : film.getGenres()) {
                if (!genreExists(g.getId())) {
                    throw new NotFoundException("Жанр с id=" + g.getId() + " не найден");
                }
            }
        }


        String sql = """
                    INSERT INTO films (name, description, release_date, duration, rating_id)
                    VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, film.getName());
            ps.setString(2, film.getDescription());
            ps.setDate(3, film.getReleaseDate() != null ? Date.valueOf(film.getReleaseDate()) : null);
            ps.setObject(4, film.getDuration());
            ps.setObject(5, film.getRating() != null ? film.getRating().getId() : null);
            return ps;
        }, keyHolder);

        Long newId = keyHolder.getKeyAs(Long.class);
        film.setId(newId);

        saveFilmGenres(film);
        loadGenresAndLikes(film);
        return film;
    }

    @Override
    public Film createFilm(Film film) {
        String sql = """
                    UPDATE films
                    SET name = ?, description = ?, release_date = ?, duration = ?, rating_id = ?
                    WHERE film_id = ?
                """;

        int updated = jdbc.update(sql,
                film.getName(),
                film.getDescription(),
                film.getReleaseDate() != null ? Date.valueOf(film.getReleaseDate()) : null,
                film.getDuration(),
                film.getRating() != null ? film.getRating().getId() : null,
                film.getId()
        );

        if (updated == 0) {
            throw new NotFoundException("Фильм с id=" + film.getId() + " не найден");
        }

        // Перезаписываем жанры:
        jdbc.update("DELETE FROM film_genres WHERE film_id = ?", film.getId());
        saveFilmGenres(film);

        loadGenresAndLikes(film);
        return film;
    }

    @Override
    public void addLike(Long filmId, Long userId) {
        String sql = """
                    MERGE INTO film_likes (film_id, user_id)
                    KEY (film_id, user_id)
                    VALUES (?, ?)
                """;
        jdbc.update(sql, filmId, userId);
    }

    @Override
    public void deleteLike(Long filmId, Long userId) {
        String sql = """
                    DELETE FROM film_likes
                    WHERE film_id = ? AND user_id = ?
                """;
        jdbc.update(sql, filmId, userId);
    }

    @Override
    public Collection<Film> getPopularFilms(int count) {
        String sql = """
                    SELECT f.film_id,
                           f.name,
                           f.description,
                           f.release_date,
                           f.duration,
                           f.rating_id,
                           r.rating AS rating_name
                    FROM films f
                    LEFT JOIN ratings r ON f.rating_id = r.rating_id
                    LEFT JOIN film_likes fl ON f.film_id = fl.film_id
                    GROUP BY f.film_id, f.name, f.description, f.release_date, f.duration, f.rating_id, r.rating
                    ORDER BY COUNT(fl.user_id) DESC
                    LIMIT ?
                """;

        List<Film> films = jdbc.query(sql, filmRowMapper, count);
        films.forEach(this::loadGenresAndLikes);
        return films;
    }

    /* ===== служебки ===== */

    private void saveFilmGenres(Film film) {
        if (film.getGenres() == null || film.getGenres().isEmpty()) {
            return;
        }

        final List<Genres> unique = film.getGenres().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(Genres::getId, g -> g, (a, b) -> a, LinkedHashMap::new),
                        m -> new ArrayList<>(m.values())
                ));

        String sql = """
                    MERGE INTO film_genres (film_id, genre_id)
                    KEY (film_id, genre_id)
                    VALUES (?, ?)
                """;

        jdbc.batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                ps.setLong(1, film.getId());
                ps.setInt(2, unique.get(i).getId());
            }

            @Override
            public int getBatchSize() {
                return unique.size();
            }
        });
    }

    private void loadGenresAndLikes(Film film) {
        // Жанры
        String gSql = """
                    SELECT g.genre_id, g.genre
                    FROM film_genres fg
                    JOIN genres g ON fg.genre_id = g.genre_id
                    WHERE fg.film_id = ?
                    ORDER BY g.genre_id
                """;

        LinkedHashSet<Genres> genres = jdbc.query(gSql, genreRowMapper, film.getId())
                .stream()
                .collect(Collectors.toCollection(LinkedHashSet::new));
        film.setGenres(genres);

        // Лайки
        String lSql = """
                    SELECT user_id
                    FROM film_likes
                    WHERE film_id = ?
                """;
        Set<Long> likes = new LinkedHashSet<>(jdbc.queryForList(lSql, Long.class, film.getId()));
        film.setLikes(likes);
    }

    private boolean ratingExists(Integer ratingId) {
        if (ratingId == null) return true;
        Integer cnt = jdbc.queryForObject(
                "SELECT COUNT(*) FROM ratings WHERE rating_id = ?",
                Integer.class, ratingId
        );
        return cnt != null && cnt > 0;
    }

    private boolean genreExists(Integer genreId) {
        Integer cnt = jdbc.queryForObject(
                "SELECT COUNT(*) FROM genres WHERE genre_id = ?",
                Integer.class, genreId
        );
        return cnt != null && cnt > 0;
    }

}