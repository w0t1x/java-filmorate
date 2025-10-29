package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dal.mappers.GenreRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.genre.Genres;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class GenreDbStorage {
    private final JdbcTemplate jdbc;
    private final GenreRowMapper mapper = new GenreRowMapper();

    public List<Genres> findAll() {
        String sql = "SELECT * FROM genres ORDER BY genre_id";
        return jdbc.query(sql, mapper);
    }

    public Genres findById(int id) {
        String sql = "SELECT * FROM genres WHERE genre_id = ?";
        List<Genres> list = jdbc.query(sql, mapper, id);
        if (list.isEmpty()) {
            throw new NotFoundException("Жанр с id=" + id + " не найден");
        }
        return list.getFirst();
    }
}
