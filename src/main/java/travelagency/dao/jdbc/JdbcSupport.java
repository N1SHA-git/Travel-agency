package travelagency.dao.jdbc;

import travelagency.exception.DataAccessException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Общий JDBC-код для всех DAO: выполнение запросов через PreparedStatement,
 * закрытие ресурсов через try-with-resources, преобразование SQLException в DataAccessException.
 * Вынесено в одно место, чтобы не дублировать код в каждом DAO.
 */
final class JdbcSupport {

    private static final Logger LOG = Logger.getLogger(JdbcSupport.class.getName());

    private JdbcSupport() {
    }

    /** Преобразует строку результата в объект. */
    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    static <T> List<T> queryList(ConnectionSource source, String sql, List<?> params, RowMapper<T> mapper) {
        try (ConnectionLease lease = source.lease();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw failure("Ошибка выполнения запроса к базе данных", sql, e);
        }
    }

    static <T> Optional<T> queryOne(ConnectionSource source, String sql, List<?> params, RowMapper<T> mapper) {
        List<T> rows = queryList(source, sql, params, mapper);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /** Запрос вида SELECT COUNT(*) / SUM(...) с одним числовым результатом. */
    static long queryLong(ConnectionSource source, String sql, List<?> params) {
        return queryOne(source, sql, params, rs -> rs.getLong(1)).orElse(0L);
    }

    /** INSERT / UPDATE / DELETE. Возвращает число затронутых строк. */
    static int update(ConnectionSource source, String sql, List<?> params) {
        try (ConnectionLease lease = source.lease();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw failure("Ошибка изменения данных в базе данных", sql, e);
        }
    }

    /** INSERT с возвратом сгенерированного первичного ключа. */
    static long insert(ConnectionSource source, String sql, List<?> params) {
        try (ConnectionLease lease = source.lease();
             PreparedStatement ps = lease.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("СУБД не вернула сгенерированный идентификатор");
            }
        } catch (SQLException e) {
            throw failure("Ошибка добавления записи в базу данных", sql, e);
        }
    }

    static void bind(PreparedStatement ps, List<?> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object value = params.get(i);
            if (value == null) {
                ps.setNull(i + 1, Types.NULL);
            } else if (value instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }

    static LocalDate date(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDate.class);
    }

    static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDateTime.class);
    }

    static DataAccessException wrap(String message, SQLException e) {
        return new DataAccessException(message, e.getSQLState(), e);
    }

    private static DataAccessException failure(String message, String sql, SQLException e) {
        LOG.log(Level.SEVERE, message + ". SQL: " + sql + ", SQLState=" + e.getSQLState(), e);
        return wrap(message, e);
    }
}
