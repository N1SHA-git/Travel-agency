package travelagency.dao.jdbc;

import travelagency.dao.TourDao;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.Page;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourSortField;
import travelagency.dto.TourView;
import travelagency.model.Tour;
import travelagency.model.TourStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class JdbcTourDao implements TourDao {

    private static final String COLUMNS =
            "id, hotel_id, start_date, end_date, price, seats_total, seats_available, status";

    private static final String VIEW_COLUMNS =
            "t.id, t.hotel_id, c.name AS country, h.name AS hotel, h.city, h.stars, t.start_date, "
                    + "t.end_date, t.price, t.seats_total, t.seats_available, t.status";
    private static final String VIEW_FROM =
            "tours t JOIN hotels h ON h.id = t.hotel_id JOIN countries c ON c.id = h.country_id";

    private final ConnectionSource source;

    public JdbcTourDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public Optional<Tour> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM tours WHERE id = ?",
                List.of(id), JdbcTourDao::map);
    }

    @Override
    public Optional<Tour> findByIdForUpdate(long id) {
        // Блокировка строки до конца транзакции: два менеджера не смогут одновременно занять последнее место
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM tours WHERE id = ? FOR UPDATE",
                List.of(id), JdbcTourDao::map);
    }

    @Override
    public Optional<TourView> findViewById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + VIEW_COLUMNS + " FROM " + VIEW_FROM + " WHERE t.id = ?",
                List.of(id), JdbcTourDao::mapView);
    }

    @Override
    public Page<TourView> search(TourSearchCriteria criteria) {
        SelectQueryBuilder builder = SelectQueryBuilder.select(VIEW_COLUMNS, VIEW_FROM);
        for (TourSortField field : TourSortField.values()) {
            builder.allowSort(field.name(), field.column());
        }
        builder.whereIfPresent("c.id = ?", criteria.countryId())
                .whereTextContains(criteria.hotelText(), "h.name", "h.city")
                .whereIfPresent("t.start_date >= ?", criteria.startFrom())
                .whereIfPresent("t.start_date <= ?", criteria.startTo())
                .whereIfPresent("t.price >= ?", criteria.minPrice())
                .whereIfPresent("t.price <= ?", criteria.maxPrice());
        if (criteria.onlyAvailable()) {
            builder.where("t.seats_available > 0 AND t.status = 'ACTIVE'");
        }
        builder.orderBy(criteria.sortField().name(), criteria.direction())
                .thenBy("t.id")
                .page(criteria.page(), criteria.pageSize());

        SqlQuery data = builder.build();
        SqlQuery count = builder.buildCount();
        long total = JdbcSupport.queryLong(source, count.sql(), count.params());
        List<TourView> items = JdbcSupport.queryList(source, data.sql(), data.params(), JdbcTourDao::mapView);
        return new Page<>(items, total, criteria.page(), criteria.pageSize());
    }

    @Override
    public Tour insert(Tour tour) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO tours (hotel_id, start_date, end_date, price, seats_total, seats_available, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                List.of(tour.hotelId(), tour.startDate(), tour.endDate(), tour.price(), tour.seatsTotal(),
                        tour.seatsAvailable(), tour.status()));
        return new Tour(id, tour.hotelId(), tour.startDate(), tour.endDate(), tour.price(), tour.seatsTotal(),
                tour.seatsAvailable(), tour.status());
    }

    @Override
    public void update(Tour tour) {
        JdbcSupport.update(source,
                "UPDATE tours SET hotel_id = ?, start_date = ?, end_date = ?, price = ?, seats_total = ?, "
                        + "seats_available = ?, status = ? WHERE id = ?",
                List.of(tour.hotelId(), tour.startDate(), tour.endDate(), tour.price(), tour.seatsTotal(),
                        tour.seatsAvailable(), tour.status(), tour.id()));
    }

    @Override
    public void updateSeatsAvailable(long tourId, int seatsAvailable) {
        JdbcSupport.update(source, "UPDATE tours SET seats_available = ? WHERE id = ?",
                List.of(seatsAvailable, tourId));
    }

    @Override
    public void delete(long id) {
        JdbcSupport.update(source, "DELETE FROM tours WHERE id = ?", List.of(id));
    }

    @Override
    public int markFinishedTours(LocalDate today) {
        return JdbcSupport.update(source,
                "UPDATE tours SET status = 'COMPLETED' WHERE status = 'ACTIVE' AND end_date < ?",
                List.of(today));
    }

    private static Tour map(ResultSet rs) throws SQLException {
        return new Tour(rs.getLong("id"), rs.getLong("hotel_id"), JdbcSupport.date(rs, "start_date"),
                JdbcSupport.date(rs, "end_date"), rs.getBigDecimal("price"), rs.getInt("seats_total"),
                rs.getInt("seats_available"), TourStatus.valueOf(rs.getString("status")));
    }

    private static TourView mapView(ResultSet rs) throws SQLException {
        return new TourView(rs.getLong("id"), rs.getLong("hotel_id"), rs.getString("country"),
                rs.getString("hotel"), rs.getString("city"), rs.getInt("stars"),
                JdbcSupport.date(rs, "start_date"), JdbcSupport.date(rs, "end_date"),
                rs.getBigDecimal("price"), rs.getInt("seats_total"), rs.getInt("seats_available"),
                TourStatus.valueOf(rs.getString("status")));
    }
}
