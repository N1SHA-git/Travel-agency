package travelagency.dao.jdbc.query;

import travelagency.dto.SortDirection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Динамический конструктор SELECT-запросов (инженерный модуль).
 *
 * <ul>
 *   <li>значения НИКОГДА не подставляются в текст SQL - только через «?» (PreparedStatement);</li>
 *   <li>условие добавляется, только если значение задано (null / пустая строка пропускаются);</li>
 *   <li>столбец сортировки берётся из белого списка, произвольная строка от пользователя не принимается;</li>
 *   <li>пагинация через LIMIT / OFFSET.</li>
 * </ul>
 */
public final class SelectQueryBuilder {

    private static final int MAX_PAGE_SIZE = 1000;

    private final String columns;
    private final String from;
    private final List<String> conditions = new ArrayList<>();
    private final List<Object> params = new ArrayList<>();
    private final Map<String, String> sortableColumns = new LinkedHashMap<>();
    private String orderBy = "";
    private String tieBreaker = "";
    private Integer limit;
    private Integer offset;

    private SelectQueryBuilder(String columns, String from) {
        this.columns = columns;
        this.from = from;
    }

    /**
     * @param columns список столбцов (константа из кода DAO)
     * @param from    часть FROM с JOIN (константа из кода DAO)
     */
    public static SelectQueryBuilder select(String columns, String from) {
        return new SelectQueryBuilder(columns, from);
    }

    /** Белый список: ключ (имя поля сортировки) -> SQL-выражение столбца. */
    public SelectQueryBuilder allowSort(String key, String column) {
        sortableColumns.put(key, column);
        return this;
    }

    /** Условие без параметров (константа из кода). */
    public SelectQueryBuilder where(String condition) {
        conditions.add(condition);
        return this;
    }

    /** Условие с одним параметром. Если value == null или пустая строка - условие не добавляется. */
    public SelectQueryBuilder whereIfPresent(String condition, Object value) {
        if (value == null || (value instanceof String s && s.isBlank())) {
            return this;
        }
        conditions.add(condition);
        params.add(value instanceof Enum<?> e ? e.name() : value);
        return this;
    }

    /** Поиск подстроки без учёта регистра сразу по нескольким столбцам: (LOWER(a) LIKE ? OR LOWER(b) LIKE ?). */
    public SelectQueryBuilder whereTextContains(String text, String... searchColumns) {
        if (text == null || text.isBlank() || searchColumns.length == 0) {
            return this;
        }
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        List<String> parts = new ArrayList<>();
        for (String column : searchColumns) {
            parts.add("LOWER(" + column + ") LIKE ? ESCAPE '\\'");
            params.add(pattern);
        }
        conditions.add("(" + String.join(" OR ", parts) + ")");
        return this;
    }

    /** Сортировка по ключу из белого списка. Неизвестный ключ - IllegalArgumentException. */
    public SelectQueryBuilder orderBy(String key, SortDirection direction) {
        String column = sortableColumns.get(key);
        if (column == null) {
            throw new IllegalArgumentException("Сортировка по полю не разрешена: " + key);
        }
        orderBy = column + " " + (direction == SortDirection.DESC ? "DESC" : "ASC");
        return this;
    }

    /** Дополнительный ключ сортировки для стабильного порядка строк (константа из кода). */
    public SelectQueryBuilder thenBy(String column) {
        tieBreaker = column;
        return this;
    }

    public SelectQueryBuilder page(int page, int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Некорректные параметры пагинации: page=" + page + ", size=" + pageSize);
        }
        this.limit = pageSize;
        this.offset = page * pageSize;
        return this;
    }

    public SqlQuery build() {
        StringBuilder sql = new StringBuilder("SELECT ").append(columns).append(" FROM ").append(from);
        appendWhere(sql);
        List<String> order = new ArrayList<>();
        if (!orderBy.isEmpty()) {
            order.add(orderBy);
        }
        if (!tieBreaker.isEmpty()) {
            order.add(tieBreaker);
        }
        if (!order.isEmpty()) {
            sql.append(" ORDER BY ").append(String.join(", ", order));
        }
        List<Object> all = new ArrayList<>(params);
        if (limit != null) {
            sql.append(" LIMIT ? OFFSET ?");
            all.add(limit);
            all.add(offset);
        }
        return new SqlQuery(sql.toString(), all);
    }

    /** Запрос количества строк с теми же условиями (без сортировки и пагинации). */
    public SqlQuery buildCount() {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ").append(from);
        appendWhere(sql);
        return new SqlQuery(sql.toString(), params);
    }

    private void appendWhere(StringBuilder sql) {
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
