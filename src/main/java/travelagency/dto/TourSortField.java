package travelagency.dto;

/** Поля, по которым разрешена сортировка туров (белый список столбцов для ORDER BY). */
public enum TourSortField {
    START_DATE("t.start_date", "Дата начала"),
    PRICE("t.price", "Цена"),
    COUNTRY("c.name", "Страна"),
    HOTEL("h.name", "Отель");

    private final String column;
    private final String title;

    TourSortField(String column, String title) {
        this.column = column;
        this.title = title;
    }

    public String column() {
        return column;
    }

    @Override
    public String toString() {
        return title;
    }
}
