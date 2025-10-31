package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dal.mappers.RatingRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.rating.Rating;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class RatingDbStorage {
    private final JdbcTemplate jdbc;
    private final RatingRowMapper mapper = new RatingRowMapper();

    public List<Rating> findAll() {
        String sql = "SELECT * FROM ratings ORDER BY rating_id";
        return jdbc.query(sql, mapper);
    }

    public Rating findById(int id) {
        String sql = "SELECT * FROM ratings WHERE rating_id = ?";
        List<Rating> list = jdbc.query(sql, mapper, id);
        if (list.isEmpty()) {
            throw new NotFoundException("Рейтинг с id=" + id + " не найден");
        }
        return list.getFirst();
    }
}
