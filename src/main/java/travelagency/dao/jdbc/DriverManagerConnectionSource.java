package travelagency.dao.jdbc;

import travelagency.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Открывает новое соединение на каждую операцию (глобального static Connection нет). */
public final class DriverManagerConnectionSource implements ConnectionSource {

    private final String url;
    private final String user;
    private final String password;

    public DriverManagerConnectionSource(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public ConnectionLease lease() {
        return new ConnectionLease(open(), true);
    }

    /** Новое соединение; закрывать должен вызывающий код. */
    Connection open() {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось подключиться к базе данных: " + e.getMessage(),
                    e.getSQLState(), e);
        }
    }
}
