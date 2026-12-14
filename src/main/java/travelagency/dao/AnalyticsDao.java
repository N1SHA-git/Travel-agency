package travelagency.dao;

import travelagency.dto.CountrySalesRow;
import travelagency.dto.ManagerPerformanceRow;
import travelagency.dto.MonthlyRevenueRow;

import java.util.List;

/** Аналитические запросы (JOIN, GROUP BY, HAVING, SUM/COUNT/AVG). */
public interface AnalyticsDao {

    /** Продажи по странам; в отчёт попадают страны, у которых не менее minBookings оплаченных путёвок. */
    List<CountrySalesRow> salesByCountry(int minBookings);

    /** Эффективность менеджеров: число путёвок, выручка, средний чек. */
    List<ManagerPerformanceRow> managerPerformance(int minBookings);

    /** Выручка по месяцам оформления (только оплаченные и завершённые путёвки). */
    List<MonthlyRevenueRow> monthlyRevenue();
}
