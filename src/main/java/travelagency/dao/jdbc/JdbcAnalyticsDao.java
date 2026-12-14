package travelagency.dao.jdbc;

import travelagency.dao.AnalyticsDao;
import travelagency.dto.CountrySalesRow;
import travelagency.dto.ManagerPerformanceRow;
import travelagency.dto.MonthlyRevenueRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Аналитика на агрегирующих SQL-запросах: JOIN + GROUP BY + HAVING + SUM/COUNT/AVG. */
public final class JdbcAnalyticsDao implements AnalyticsDao {

    private static final String SALES_BY_COUNTRY_SQL =
            "SELECT c.name AS country, COUNT(b.id) AS bookings_count, SUM(b.persons_count) AS persons_count, "
                    + "SUM(b.total_price) AS revenue "
                    + "FROM bookings b "
                    + "JOIN tours t ON t.id = b.tour_id "
                    + "JOIN hotels h ON h.id = t.hotel_id "
                    + "JOIN countries c ON c.id = h.country_id "
                    + "WHERE b.status IN ('PAID', 'COMPLETED') "
                    + "GROUP BY c.name "
                    + "HAVING COUNT(b.id) >= ? "
                    + "ORDER BY revenue DESC";

    private static final String MANAGER_PERFORMANCE_SQL =
            "SELECT u.full_name AS manager, COUNT(b.id) AS bookings_count, SUM(b.total_price) AS revenue, "
                    + "AVG(b.total_price) AS average_check "
                    + "FROM bookings b "
                    + "JOIN users u ON u.id = b.manager_id "
                    + "WHERE b.status <> 'CANCELLED' "
                    + "GROUP BY u.full_name "
                    + "HAVING COUNT(b.id) >= ? "
                    + "ORDER BY revenue DESC";

    private static final String MONTHLY_REVENUE_SQL =
            "SELECT EXTRACT(YEAR FROM b.created_at) AS period_year, EXTRACT(MONTH FROM b.created_at) AS period_month, "
                    + "COUNT(b.id) AS bookings_count, SUM(b.total_price) AS revenue "
                    + "FROM bookings b "
                    + "WHERE b.status IN ('PAID', 'COMPLETED') "
                    + "GROUP BY EXTRACT(YEAR FROM b.created_at), EXTRACT(MONTH FROM b.created_at) "
                    + "HAVING SUM(b.total_price) > ? "
                    + "ORDER BY period_year, period_month";

    private final ConnectionSource source;

    public JdbcAnalyticsDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public List<CountrySalesRow> salesByCountry(int minBookings) {
        return JdbcSupport.queryList(source, SALES_BY_COUNTRY_SQL, List.of(minBookings),
                rs -> new CountrySalesRow(rs.getString("country"), rs.getLong("bookings_count"),
                        rs.getLong("persons_count"), rs.getBigDecimal("revenue")));
    }

    @Override
    public List<ManagerPerformanceRow> managerPerformance(int minBookings) {
        return JdbcSupport.queryList(source, MANAGER_PERFORMANCE_SQL, List.of(minBookings),
                rs -> new ManagerPerformanceRow(rs.getString("manager"), rs.getLong("bookings_count"),
                        rs.getBigDecimal("revenue"),
                        rs.getBigDecimal("average_check").setScale(2, RoundingMode.HALF_UP)));
    }

    @Override
    public List<MonthlyRevenueRow> monthlyRevenue() {
        return JdbcSupport.queryList(source, MONTHLY_REVENUE_SQL, List.of(BigDecimal.ZERO),
                rs -> new MonthlyRevenueRow(rs.getInt("period_year"), rs.getInt("period_month"),
                        rs.getLong("bookings_count"), rs.getBigDecimal("revenue")));
    }
}
