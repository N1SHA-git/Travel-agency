package travelagency.dao.jdbc;

import travelagency.dao.ClientDao;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.SortDirection;
import travelagency.model.Client;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcClientDao implements ClientDao {

    private static final String COLUMNS = "id, full_name, passport_number, phone, email, created_at";
    private static final int SEARCH_LIMIT = 500;

    private final ConnectionSource source;

    public JdbcClientDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public Optional<Client> findById(long id) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM clients WHERE id = ?",
                List.of(id), JdbcClientDao::map);
    }

    @Override
    public List<Client> search(String text) {
        SqlQuery query = SelectQueryBuilder.select(COLUMNS, "clients")
                .allowSort("NAME", "full_name")
                .whereTextContains(text, "full_name", "phone", "passport_number")
                .orderBy("NAME", SortDirection.ASC)
                .thenBy("id")
                .page(0, SEARCH_LIMIT)
                .build();
        return JdbcSupport.queryList(source, query.sql(), query.params(), JdbcClientDao::map);
    }

    @Override
    public Optional<Client> findByPassport(String passportNumber) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM clients WHERE passport_number = ?",
                List.of(passportNumber), JdbcClientDao::map);
    }

    @Override
    public Client insert(Client client) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO clients (full_name, passport_number, phone, email, created_at) VALUES (?, ?, ?, ?, ?)",
                List.of(client.fullName(), client.passportNumber(), client.phone(), client.email(),
                        client.createdAt()));
        return new Client(id, client.fullName(), client.passportNumber(), client.phone(), client.email(),
                client.createdAt());
    }

    @Override
    public void update(Client client) {
        JdbcSupport.update(source,
                "UPDATE clients SET full_name = ?, passport_number = ?, phone = ?, email = ? WHERE id = ?",
                List.of(client.fullName(), client.passportNumber(), client.phone(), client.email(), client.id()));
    }

    @Override
    public void delete(long id) {
        JdbcSupport.update(source, "DELETE FROM clients WHERE id = ?", List.of(id));
    }

    private static Client map(ResultSet rs) throws SQLException {
        return new Client(rs.getLong("id"), rs.getString("full_name"), rs.getString("passport_number"),
                rs.getString("phone"), rs.getString("email"), JdbcSupport.dateTime(rs, "created_at"));
    }
}
