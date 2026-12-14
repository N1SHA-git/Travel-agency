package travelagency.dao.jdbc;

import travelagency.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * «Аренда» соединения для try-with-resources.
 * Если соединение открыто специально для этой операции - оно закрывается в close();
 * если соединение принадлежит транзакции - его закрывает владелец (TransactionRunner).
 */
public final class ConnectionLease implements AutoCloseable {

    private final Connection connection;
    private final boolean owned;

    ConnectionLease(Connection connection, boolean owned) {
        this.connection = connection;
        this.owned = owned;
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public void close() {
        if (!owned) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось закрыть соединение с БД", e.getSQLState(), e);
        }
    }
}
