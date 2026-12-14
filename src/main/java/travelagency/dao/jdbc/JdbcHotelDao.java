package travelagency.dao.jdbc;

import travelagency.dao.HotelDao;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.SortDirection;
import travelagency.model.Hotel;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcHotelDao implements HotelDao {

    private static final String COLUMNS = "id, country_id, name, city, stars";

    private final ConnectionSource source;

    public JdbcHotelDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public List<Hotel> findByCountry(Long countryId) {
        SqlQuery query = SelectQueryBuilder.select(COLUMNS, "hotels")
                .allowSort("NAME", "name")
                .whereIfPresent("country_id = ?", countryId)
                .orderBy("NAME", SortDirection.ASC)
                .thenBy("id")
                .build();
        return JdbcSupport.queryList(source, query.sql(), query.params(), JdbcHotelDao::map);
    }

    @Override
    public Optional<Hotel> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM hotels WHERE id = ?",
                List.of(id), JdbcHotelDao::map);
    }

    @Override
    public Hotel insert(Hotel hotel) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO hotels (country_id, name, city, stars) VALUES (?, ?, ?, ?)",
                List.of(hotel.countryId(), hotel.name(), hotel.city(), hotel.stars()));
        return new Hotel(id, hotel.countryId(), hotel.name(), hotel.city(), hotel.stars());
    }

    private static Hotel map(ResultSet rs) throws SQLException {
        return new Hotel(rs.getLong("id"), rs.getLong("country_id"), rs.getString("name"),
                rs.getString("city"), rs.getInt("stars"));
    }
}
