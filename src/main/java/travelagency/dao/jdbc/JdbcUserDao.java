package travelagency.dao.jdbc;

import travelagency.dao.UserDao;
import travelagency.model.Role;
import travelagency.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcUserDao implements UserDao {

    private static final String COLUMNS =
            "id, username, full_name, role, password_hash, password_salt, created_at";

    private final ConnectionSource source;

    public JdbcUserDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM users WHERE username = ?",
                List.of(username), JdbcUserDao::map);
    }

    @Override
    public Optional<User> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM users WHERE id = ?",
                List.of(id), JdbcUserDao::map);
    }

    @Override
    public List<User> findAll() {
        return JdbcSupport.queryList(source, "SELECT " + COLUMNS + " FROM users ORDER BY username",
                List.of(), JdbcUserDao::map);
    }

    @Override
    public User insert(User user) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO users (username, full_name, role, password_hash, password_salt, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                List.of(user.username(), user.fullName(), user.role(), user.passwordHash(),
                        user.passwordSalt(), user.createdAt()));
        return new User(id, user.username(), user.fullName(), user.role(), user.passwordHash(),
                user.passwordSalt(), user.createdAt());
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getLong("id"), rs.getString("username"), rs.getString("full_name"),
                Role.valueOf(rs.getString("role")), rs.getString("password_hash"),
                rs.getString("password_salt"), JdbcSupport.dateTime(rs, "created_at"));
    }
}
