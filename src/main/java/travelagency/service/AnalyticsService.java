package travelagency.service;

import travelagency.dto.ReportTable;
import travelagency.dto.ReportType;
import travelagency.security.UserSession;

/** Аналитические отчёты (только администратор). */
public interface AnalyticsService {

    /**
     * @param minBookings минимальное число путёвок, чтобы строка попала в отчёт (условие HAVING)
     */
    ReportTable build(UserSession actor, ReportType type, int minBookings);
}
