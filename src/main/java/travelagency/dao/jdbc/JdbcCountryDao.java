package travelagency.dao.jdbc;

import travelagency.dao.CountryDao;
import travelagency.model.Country;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcCountryDao implements CountryDao {

    private final ConnectionSource source;

    public JdbcCountryDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public List<Country> findAll() {
        return JdbcSupport.queryList(source, "SELECT id, name, iso_code FROM countries ORDER BY name",
                List.of(), JdbcCountryDao::map);
    }

    @Override
    public Optional<Country> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT id, name, iso_code FROM countries WHERE id = ?",
                List.of(id), JdbcCountryDao::map);
    }

    @Override
    public Country insert(Country country) {
        long id = JdbcSupport.insert(source, "INSERT INTO countries (name, iso_code) VALUES (?, ?)",
                List.of(country.name(), country.isoCode()));
        return new Country(id, country.name(), country.isoCode());
    }

    private static Country map(ResultSet rs) throws SQLException {
        return new Country(rs.getLong("id"), rs.getString("name"), rs.getString("iso_code"));
    }
}
