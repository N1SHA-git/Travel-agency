package travelagency.dto;

import java.util.List;

/**
 * Одна страница результатов поиска.
 *
 * @param page номер страницы, начиная с 0
 */
public record Page<T>(List<T> items, long total, int page, int pageSize) {

    public Page {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
    }
}
