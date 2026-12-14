package travelagency.dao.jdbc;

import travelagency.dao.BookingDao;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingSortField;
import travelagency.dto.BookingView;
import travelagency.dto.Page;
import travelagency.model.Booking;
import travelagency.model.BookingStatus;
import travelagency.model.ContractStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class JdbcBookingDao implements BookingDao {

    private static final String COLUMNS = "id, tour_id, client_id, manager_id, persons_count, "
            + "discount_percent, total_price, status, created_at, paid_at";

    private static final String VIEW_COLUMNS =
            "b.id, b.tour_id, b.client_id, cl.full_name AS client_name, c.name AS country, h.name AS hotel, "
                    + "t.start_date, t.end_date, b.persons_count, b.discount_percent, b.total_price, b.status, "
                    + "u.full_name AS manager_name, b.created_at, k.id AS contract_id, k.contract_number, "
                    + "k.status AS contract_status";
    private static final String VIEW_FROM = "bookings b "
            + "JOIN tours t ON t.id = b.tour_id "
            + "JOIN hotels h ON h.id = t.hotel_id "
            + "JOIN countries c ON c.id = h.country_id "
            + "JOIN clients cl ON cl.id = b.client_id "
            + "JOIN users u ON u.id = b.manager_id "
            + "JOIN contracts k ON k.booking_id = b.id";

    private final ConnectionSource source;

    public JdbcBookingDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public Optional<Booking> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM bookings WHERE id = ?",
                List.of(id), JdbcBookingDao::map);
    }

    @Override
    public Optional<Booking> findByIdForUpdate(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM bookings WHERE id = ? FOR UPDATE",
                List.of(id), JdbcBookingDao::map);
    }

    @Override
    public Optional<BookingView> findViewById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + VIEW_COLUMNS + " FROM " + VIEW_FROM + " WHERE b.id = ?",
                List.of(id), JdbcBookingDao::mapView);
    }

    @Override
    public Page<BookingView> search(BookingSearchCriteria criteria) {
        SelectQueryBuilder builder = SelectQueryBuilder.select(VIEW_COLUMNS, VIEW_FROM);
        for (BookingSortField field : BookingSortField.values()) {
            builder.allowSort(field.name(), field.column());
        }
        LocalDateTime from = criteria.createdFrom() == null ? null : criteria.createdFrom().atStartOfDay();
        LocalDateTime toExclusive = criteria.createdTo() == null ? null : criteria.createdTo().plusDays(1).atStartOfDay();
        builder.whereTextContains(criteria.clientText(), "cl.full_name", "k.contract_number")
                .whereIfPresent("b.status = ?", criteria.status())
                .whereIfPresent("b.created_at >= ?", from)
                .whereIfPresent("b.created_at < ?", toExclusive)
                .orderBy(criteria.sortField().name(), criteria.direction())
                .thenBy("b.id")
                .page(criteria.page(), criteria.pageSize());

        SqlQuery data = builder.build();
        SqlQuery count = builder.buildCount();
        long total = JdbcSupport.queryLong(source, count.sql(), count.params());
        List<BookingView> items = JdbcSupport.queryList(source, data.sql(), data.params(), JdbcBookingDao::mapView);
        return new Page<>(items, total, criteria.page(), criteria.pageSize());
    }

    @Override
    public Booking insert(Booking b) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO bookings (tour_id, client_id, manager_id, persons_count, discount_percent, "
                        + "total_price, status, created_at, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                java.util.Arrays.asList(b.tourId(), b.clientId(), b.managerId(), b.personsCount(),
                        b.discountPercent(), b.totalPrice(), b.status(), b.createdAt(), b.paidAt()));
        return new Booking(id, b.tourId(), b.clientId(), b.managerId(), b.personsCount(), b.discountPercent(),
                b.totalPrice(), b.status(), b.createdAt(), b.paidAt());
    }

    @Override
    public void updateStatus(long id, BookingStatus status, LocalDateTime paidAt) {
        if (paidAt == null) {
            JdbcSupport.update(source, "UPDATE bookings SET status = ? WHERE id = ?", List.of(status, id));
        } else {
            JdbcSupport.update(source, "UPDATE bookings SET status = ?, paid_at = ? WHERE id = ?",
                    List.of(status, paidAt, id));
        }
    }

    @Override
    public boolean existsActiveForClientAndTour(long clientId, long tourId) {
        return JdbcSupport.queryLong(source,
                "SELECT COUNT(*) FROM bookings WHERE client_id = ? AND tour_id = ? AND status IN ('NEW', 'PAID')",
                List.of(clientId, tourId)) > 0;
    }

    @Override
    public List<Long> findUnpaidCreatedBefore(LocalDateTime threshold) {
        return JdbcSupport.queryList(source,
                "SELECT id FROM bookings WHERE status = 'NEW' AND created_at < ? ORDER BY id",
                List.of(threshold), rs -> rs.getLong("id"));
    }

    @Override
    public int completePaidForFinishedTours(LocalDate today) {
        return JdbcSupport.update(source,
                "UPDATE bookings SET status = 'COMPLETED' WHERE status = 'PAID' "
                        + "AND tour_id IN (SELECT id FROM tours WHERE end_date < ?)",
                List.of(today));
    }

    private static Booking map(ResultSet rs) throws SQLException {
        return new Booking(rs.getLong("id"), rs.getLong("tour_id"), rs.getLong("client_id"),
                rs.getLong("manager_id"), rs.getInt("persons_count"), rs.getBigDecimal("discount_percent"),
                rs.getBigDecimal("total_price"), BookingStatus.valueOf(rs.getString("status")),
                JdbcSupport.dateTime(rs, "created_at"), JdbcSupport.dateTime(rs, "paid_at"));
    }

    private static BookingView mapView(ResultSet rs) throws SQLException {
        return new BookingView(rs.getLong("id"), rs.getLong("tour_id"), rs.getLong("client_id"),
                rs.getString("client_name"), rs.getString("country"), rs.getString("hotel"),
                JdbcSupport.date(rs, "start_date"), JdbcSupport.date(rs, "end_date"),
                rs.getInt("persons_count"), rs.getBigDecimal("discount_percent"),
                rs.getBigDecimal("total_price"), BookingStatus.valueOf(rs.getString("status")),
                rs.getString("manager_name"), JdbcSupport.dateTime(rs, "created_at"),
                rs.getLong("contract_id"), rs.getString("contract_number"),
                ContractStatus.valueOf(rs.getString("contract_status")));
    }
}
