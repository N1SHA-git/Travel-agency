package travelagency.dto;

import travelagency.model.BookingStatus;

import java.time.LocalDate;

/** Критерии поиска в журнале путёвок. Поля со значением null игнорируются. */
public record BookingSearchCriteria(String clientText, BookingStatus status, LocalDate createdFrom,
                                    LocalDate createdTo, BookingSortField sortField,
                                    SortDirection direction, int page, int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public BookingSearchCriteria {
        if (sortField == null) {
            sortField = BookingSortField.CREATED_AT;
        }
        if (direction == null) {
            direction = SortDirection.DESC;
        }
        if (page < 0) {
            page = 0;
        }
        if (pageSize <= 0) {
            pageSize = DEFAULT_PAGE_SIZE;
        }
    }

    public static BookingSearchCriteria none() {
        return new BookingSearchCriteria(null, null, null, null, null, null, 0, DEFAULT_PAGE_SIZE);
    }

    public BookingSearchCriteria withPageSize(int newPage, int newSize) {
        return new BookingSearchCriteria(clientText, status, createdFrom, createdTo,
                sortField, direction, newPage, newSize);
    }
}
