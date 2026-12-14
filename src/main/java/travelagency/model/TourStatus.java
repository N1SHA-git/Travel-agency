package travelagency.model;

/** Статус тура в каталоге. */
public enum TourStatus {
    ACTIVE("Активен"),
    CANCELLED("Отменён"),
    COMPLETED("Завершён");

    private final String title;

    TourStatus(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
