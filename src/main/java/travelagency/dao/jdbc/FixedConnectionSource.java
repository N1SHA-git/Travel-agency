package travelagency.dao.jdbc;

import java.sql.Connection;

/** Отдаёт одно и то же соединение, которое принадлежит текущей транзакции. */
final class FixedConnectionSource implements ConnectionSource {

    private final Connection connection;

    FixedConnectionSource(Connection connection) {
        this.connection = connection;
    }

    @Override
    public ConnectionLease lease() {
        return new ConnectionLease(connection, false);
    }
}
