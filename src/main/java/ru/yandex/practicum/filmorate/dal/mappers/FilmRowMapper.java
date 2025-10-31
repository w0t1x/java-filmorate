package ru.yandex.practicum.filmorate.dal.mappers;

import org.springframework.jdbc.core.RowMapper;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.rating.Rating;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;

public class FilmRowMapper implements RowMapper<Film> {
    @Override
    public Film mapRow(ResultSet rs, int rowNum) throws SQLException {
        Film f = new Film();

        f.setId(rs.getLong("film_id"));
        f.setName(rs.getString("name"));
        f.setDescription(rs.getString("description"));

        Date rd = rs.getDate("release_date");
        if (rd != null) {
            f.setReleaseDate(rd.toLocalDate());
        }

        f.setDuration(rs.getLong("duration"));

        Integer ratingId = (Integer) rs.getObject("rating_id");
        String ratingName = rs.getString("rating_name"); // см. алиас ниже в SQL
        if (ratingId != null) {
            Rating r = new Rating();
            r.setId(ratingId);
            r.setName(ratingName);
            f.setRating(r);
        }

        f.setGenres(new LinkedHashSet<>());
        f.setLikes(new LinkedHashSet<>());
        return f;
    }
}

