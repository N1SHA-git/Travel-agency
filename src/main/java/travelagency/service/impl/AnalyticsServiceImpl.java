package travelagency.service.impl;

import travelagency.dao.AnalyticsDao;
import travelagency.dto.ReportTable;
import travelagency.dto.ReportType;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.AnalyticsService;
import travelagency.util.Money;
import travelagency.validation.Validators;

import java.util.List;

public final class AnalyticsServiceImpl implements AnalyticsService {

    private final AnalyticsDao analytics;

    public AnalyticsServiceImpl(AnalyticsDao analytics) {
        this.analytics = analytics;
    }

    @Override
    public ReportTable build(UserSession actor, ReportType type, int minBookings) {
        AccessGuard.requireAdmin(actor);
        Validators.requireRange("Минимум путёвок", minBookings, 0, 1000);
        return switch (type) {
            case COUNTRY_SALES -> new ReportTable(type.title(),
                    List.of("Страна", "Путёвок", "Туристов", "Выручка"),
                    analytics.salesByCountry(minBookings).stream()
                            .map(r -> List.of(r.country(), String.valueOf(r.bookingsCount()),
                                    String.valueOf(r.personsCount()), Money.plain(r.revenue())))
                            .toList());
            case MANAGER_PERFORMANCE -> new ReportTable(type.title(),
                    List.of("Менеджер", "Путёвок", "Выручка", "Средний чек"),
                    analytics.managerPerformance(minBookings).stream()
                            .map(r -> List.of(r.manager(), String.valueOf(r.bookingsCount()),
                                    Money.plain(r.revenue()), Money.plain(r.averageCheck())))
                            .toList());
            case MONTHLY_REVENUE -> new ReportTable(type.title(),
                    List.of("Месяц", "Путёвок", "Выручка"),
                    analytics.monthlyRevenue().stream()
                            .map(r -> List.of(String.format("%04d-%02d", r.year(), r.month()),
                                    String.valueOf(r.bookingsCount()), Money.plain(r.revenue())))
                            .toList());
        };
    }
}
