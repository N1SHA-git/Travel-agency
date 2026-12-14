package travelagency.dto;

/** Поля, по которым разрешена сортировка журнала путёвок (белый список столбцов). */
public enum BookingSortField {
    CREATED_AT("b.created_at", "Дата оформления"),
    TOTAL_PRICE("b.total_price", "Сумма"),
    CLIENT("cl.full_name", "Клиент"),
    STATUS("b.status", "Статус");

    private final String column;
    private final String title;

    BookingSortField(String column, String title) {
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
