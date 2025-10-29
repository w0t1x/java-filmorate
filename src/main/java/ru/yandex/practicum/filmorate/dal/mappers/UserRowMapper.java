package ru.yandex.practicum.filmorate.dal.mappers;

import org.springframework.jdbc.core.RowMapper;
import ru.yandex.practicum.filmorate.model.user.User;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;

public class UserRowMapper implements RowMapper<User> {
    @Override
    public User mapRow(ResultSet rs, int rowNum) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("user_id"));
        u.setEmail(rs.getString("email"));
        u.setLogin(rs.getString("login"));
        u.setName(rs.getString("name"));

        Date bd = rs.getDate("birthday");
        if (bd != null) {
            u.setBirthday(bd.toLocalDate());
        }

        // заполним пустой сет, потом DAO догрузит реальных друзей
        u.setFriends(new LinkedHashSet<>());
        return u;
    }
}