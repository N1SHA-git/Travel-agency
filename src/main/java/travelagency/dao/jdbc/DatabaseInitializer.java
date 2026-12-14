package travelagency.dao.jdbc;

import travelagency.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * «Чистый старт»: при запуске на пустой базе приложение само создаёт таблицы (schema.sql)
 * и загружает начальные тестовые данные (data.sql). Оба файла лежат в resources/db.
 */
public final class DatabaseInitializer {

    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class.getName());
    private static final String SCHEMA_RESOURCE = "/db/schema.sql";
    private static final String DATA_RESOURCE = "/db/data.sql";

    private final ConnectionSource source;

    public DatabaseInitializer(ConnectionSource source) {
        this.source = source;
    }

    public void initialize() {
        runScript(SCHEMA_RESOURCE);
        long users = JdbcSupport.queryLong(source, "SELECT COUNT(*) FROM users", List.of());
        if (users == 0) {
            LOG.info("База данных пуста - загружаются начальные данные");
            runScript(DATA_RESOURCE);
        }
        LOG.info("База данных готова к работе");
    }

    private void runScript(String resource) {
        List<String> statements = splitStatements(readResource(resource));
        try (ConnectionLease lease = source.lease()) {
            Connection connection = lease.connection();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : statements) {
                    statement.execute(sql);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
            LOG.info("Выполнен скрипт " + resource + " (команд: " + statements.size() + ")");
        } catch (SQLException e) {
            throw JdbcSupport.wrap("Ошибка выполнения скрипта " + resource + ": " + e.getMessage(), e);
        }
    }

    private static String readResource(String resource) {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new DataAccessException("Не найден ресурс " + resource, null);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Не удалось прочитать ресурс " + resource, e);
        }
    }

    /** Делит SQL-скрипт на отдельные команды по «;», игнорируя комментарии и «;» внутри строковых литералов. */
    static List<String> splitStatements(String script) {
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        for (char ch : withoutComments.toString().toCharArray()) {
            if (ch == '\'') {
                inQuote = !inQuote;
            }
            if (ch == ';' && !inQuote) {
                addIfNotBlank(result, current);
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        addIfNotBlank(result, current);
        return result;
    }

    private static void addIfNotBlank(List<String> target, StringBuilder sql) {
        String trimmed = sql.toString().trim();
        if (!trimmed.isEmpty()) {
            target.add(trimmed);
        }
    }
}
