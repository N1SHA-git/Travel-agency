package travelagency.dao.jdbc;

import travelagency.dao.TransactionRunner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ручное управление транзакцией JDBC:
 * setAutoCommit(false) -> выполнение работы -> commit(); при ошибке - rollback();
 * в finally автокоммит восстанавливается.
 */
public final class JdbcTransactionRunner implements TransactionRunner {

    private static final Logger LOG = Logger.getLogger(JdbcTransactionRunner.class.getName());

    private final DriverManagerConnectionSource source;

    public JdbcTransactionRunner(DriverManagerConnectionSource source) {
        this.source = source;
    }

    @Override
    public <T> T execute(TransactionalWork<T> work) {
        try (Connection connection = source.open()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(new JdbcDaoContext(new FixedConnectionSource(connection)));
                connection.commit();
                return result;
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                restoreAutoCommit(connection);
            }
        } catch (SQLException e) {
            throw JdbcSupport.wrap("Ошибка выполнения транзакции", e);
        }
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
            LOG.log(Level.WARNING, "Транзакция отменена (rollback)");
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Не удалось выполнить rollback", e);
        }
    }

    private static void restoreAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Не удалось восстановить autoCommit", e);
        }
    }
}
