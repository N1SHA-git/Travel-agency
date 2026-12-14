package travelagency.dao.jdbc;

import travelagency.dao.ContractDao;
import travelagency.dao.jdbc.query.SelectQueryBuilder;
import travelagency.dao.jdbc.query.SqlQuery;
import travelagency.dto.ContractView;
import travelagency.dto.SortDirection;
import travelagency.model.Contract;
import travelagency.model.ContractStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class JdbcContractDao implements ContractDao {

    private static final String COLUMNS =
            "id, booking_id, contract_number, amount, status, signed_date, created_at";

    private static final String VIEW_COLUMNS =
            "k.id, k.booking_id, k.contract_number, cl.full_name AS client_name, cl.passport_number, "
                    + "c.name AS country, h.name AS hotel, t.start_date, t.end_date, b.persons_count, "
                    + "k.amount, k.status, k.signed_date, k.created_at";
    private static final String VIEW_FROM = "contracts k "
            + "JOIN bookings b ON b.id = k.booking_id "
            + "JOIN clients cl ON cl.id = b.client_id "
            + "JOIN tours t ON t.id = b.tour_id "
            + "JOIN hotels h ON h.id = t.hotel_id "
            + "JOIN countries c ON c.id = h.country_id";
    private static final int SEARCH_LIMIT = 500;

    private final ConnectionSource source;

    public JdbcContractDao(ConnectionSource source) {
        this.source = source;
    }

    @Override
    public Contract insert(Contract contract) {
        long id = JdbcSupport.insert(source,
                "INSERT INTO contracts (booking_id, contract_number, amount, status, signed_date, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                Arrays.asList(contract.bookingId(), contract.number(), contract.amount(), contract.status(),
                        contract.signedDate(), contract.createdAt()));
        return new Contract(id, contract.bookingId(), contract.number(), contract.amount(), contract.status(),
                contract.signedDate(), contract.createdAt());
    }

    @Override
    public Optional<Contract> findByBookingId(long bookingId) {
        return JdbcSupport.queryOne(source, "SELECT " + COLUMNS + " FROM contracts WHERE booking_id = ?",
                List.of(bookingId), JdbcContractDao::map);
    }

    @Override
    public Optional<ContractView> findViewById(long id) {
        return JdbcSupport.queryOne(source,
                "SELECT " + VIEW_COLUMNS + " FROM " + VIEW_FROM + " WHERE k.id = ?",
                List.of(id), JdbcContractDao::mapView);
    }

    @Override
    public List<ContractView> search(String text) {
        SqlQuery query = SelectQueryBuilder.select(VIEW_COLUMNS, VIEW_FROM)
                .allowSort("CREATED_AT", "k.created_at")
                .whereTextContains(text, "k.contract_number", "cl.full_name")
                .orderBy("CREATED_AT", SortDirection.DESC)
                .thenBy("k.id")
                .page(0, SEARCH_LIMIT)
                .build();
        return JdbcSupport.queryList(source, query.sql(), query.params(), JdbcContractDao::mapView);
    }

    @Override
    public void updateStatus(long id, ContractStatus status, LocalDate signedDate) {
        if (signedDate == null) {
            JdbcSupport.update(source, "UPDATE contracts SET status = ? WHERE id = ?", List.of(status, id));
        } else {
            JdbcSupport.update(source, "UPDATE contracts SET status = ?, signed_date = ? WHERE id = ?",
                    List.of(status, signedDate, id));
        }
    }

    private static Contract map(ResultSet rs) throws SQLException {
        return new Contract(rs.getLong("id"), rs.getLong("booking_id"), rs.getString("contract_number"),
                rs.getBigDecimal("amount"), ContractStatus.valueOf(rs.getString("status")),
                JdbcSupport.date(rs, "signed_date"), JdbcSupport.dateTime(rs, "created_at"));
    }

    private static ContractView mapView(ResultSet rs) throws SQLException {
        return new ContractView(rs.getLong("id"), rs.getLong("booking_id"), rs.getString("contract_number"),
                rs.getString("client_name"), rs.getString("passport_number"), rs.getString("country"),
                rs.getString("hotel"), JdbcSupport.date(rs, "start_date"), JdbcSupport.date(rs, "end_date"),
                rs.getInt("persons_count"), rs.getBigDecimal("amount"),
                ContractStatus.valueOf(rs.getString("status")), JdbcSupport.date(rs, "signed_date"),
                JdbcSupport.dateTime(rs, "created_at"));
    }
}
