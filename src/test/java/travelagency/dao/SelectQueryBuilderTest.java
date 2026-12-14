package travelagency.dao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.SortDirection;
import travelagency.model.BookingStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectQueryBuilderTest {

    @Test
    @DisplayName("Без условий: запрос без WHERE")
    void noConditions() {
        SqlQuery q = SelectQueryBuilder.select("id, name", "countries").build();
        assertEquals("SELECT id, name FROM countries", q.sql());
        assertTrue(q.params().isEmpty());
    }

    @Test
    @DisplayName("Пустые значения фильтров пропускаются")
    void blankValuesAreSkipped() {
        SqlQuery q = SelectQueryBuilder.select("id", "tours t")
                .whereIfPresent("t.price >= ?", null)
                .whereIfPresent("t.city = ?", "  ")
                .whereTextContains("", "t.name")
                .build();
        assertEquals("SELECT id FROM tours t", q.sql());
    }

    @Test
    @DisplayName("Фильтры, сортировка и пагинация собираются в параметризованный запрос")
    void filtersSortAndPaging() {
        SqlQuery q = SelectQueryBuilder.select("t.id", "tours t")
                .allowSort("PRICE", "t.price")
                .whereIfPresent("t.price >= ?", new BigDecimal("500"))
                .whereIfPresent("b.status = ?", BookingStatus.PAID)
                .orderBy("PRICE", SortDirection.DESC)
                .thenBy("t.id")
                .page(2, 20)
                .build();
        assertEquals("SELECT t.id FROM tours t WHERE t.price >= ? AND b.status = ? "
                + "ORDER BY t.price DESC, t.id LIMIT ? OFFSET ?", q.sql());
        assertEquals(List.of(new BigDecimal("500"), "PAID", 20, 40), q.params());
    }

    @Test
    @DisplayName("Сортировка по столбцу вне белого списка запрещена (защита от SQL-инъекции)")
    void sortOutsideWhitelistRejected() {
        SelectQueryBuilder builder = SelectQueryBuilder.select("id", "tours").allowSort("PRICE", "price");
        assertThrows(IllegalArgumentException.class,
                () -> builder.orderBy("price; DROP TABLE tours", SortDirection.ASC));
    }

    @Test
    @DisplayName("Текст поиска попадает только в параметры, спецсимволы LIKE экранируются")
    void likeTextIsParameterisedAndEscaped() {
        SqlQuery q = SelectQueryBuilder.select("id", "clients")
                .whereTextContains("50%_Off'; --", "full_name", "phone")
                .build();
        assertEquals("SELECT id FROM clients WHERE (LOWER(full_name) LIKE ? ESCAPE '\\' "
                + "OR LOWER(phone) LIKE ? ESCAPE '\\')", q.sql());
        assertEquals("%50\\%\\_off'; --%", q.params().get(0));
    }

    @Test
    @DisplayName("Запрос количества строк использует те же условия, но без сортировки и LIMIT")
    void countQuery() {
        SelectQueryBuilder builder = SelectQueryBuilder.select("t.id", "tours t")
                .allowSort("PRICE", "t.price")
                .whereIfPresent("t.price >= ?", 100)
                .orderBy("PRICE", SortDirection.ASC)
                .page(0, 10);
        SqlQuery count = builder.buildCount();
        assertEquals("SELECT COUNT(*) FROM tours t WHERE t.price >= ?", count.sql());
        assertEquals(List.of(100), count.params());
    }

    @Test
    @DisplayName("Некорректная пагинация отклоняется")
    void invalidPaging() {
        SelectQueryBuilder builder = SelectQueryBuilder.select("id", "tours");
        assertThrows(IllegalArgumentException.class, () -> builder.page(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> builder.page(0, 0));
    }
}
