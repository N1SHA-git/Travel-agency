package travelagency.dao.jdbc.query;

import java.util.List;

/** Готовый параметризованный запрос: текст SQL с «?» и список значений параметров. */
public record SqlQuery(String sql, List<Object> params) {

    public SqlQuery {
        params = List.copyOf(params);
    }
}
