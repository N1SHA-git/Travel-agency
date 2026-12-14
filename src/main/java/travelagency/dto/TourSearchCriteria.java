package travelagency.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Критерии поиска туров. Любое поле может быть null - тогда условие не применяется.
 * Фильтрация, сортировка и пагинация выполняются на уровне SQL.
 */
public record TourSearchCriteria(Long countryId, String hotelText, LocalDate startFrom, LocalDate startTo,
                                 BigDecimal minPrice, BigDecimal maxPrice, boolean onlyAvailable,
                                 TourSortField sortField, SortDirection direction, int page, int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public TourSearchCriteria {
        if (sortField == null) {
            sortField = TourSortField.START_DATE;
        }
        if (direction == null) {
            direction = SortDirection.ASC;
        }
        if (page < 0) {
            page = 0;
        }
        if (pageSize <= 0) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
    }

    /** Без фильтров, первая страница. */
    public static TourSearchCriteria none() {
        return new TourSearchCriteria(null, null, null, null, null, null, false,
                null, null, 0, DEFAULT_PAGE_SIZE);
    }
}
