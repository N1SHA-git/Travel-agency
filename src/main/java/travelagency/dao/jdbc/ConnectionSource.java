package travelagency.dao.jdbc;

/** Источник соединений для JDBC-реализаций DAO. */
public interface ConnectionSource {

    /** Выдаёт соединение. Использовать только в try-with-resources. */
    ConnectionLease lease();
}
