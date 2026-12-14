package travelagency.dto;

/** Виды аналитических отчётов. */
public enum ReportType {
    COUNTRY_SALES("Продажи по странам"),
    MANAGER_PERFORMANCE("Эффективность менеджеров"),
    MONTHLY_REVENUE("Выручка по месяцам");

    private final String title;

    ReportType(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    @Override
    public String toString() {
        return title;
    }
}
