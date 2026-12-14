package travelagency.dao.jdbc;

import travelagency.dao.BookingDao;
import travelagency.dao.ClientDao;
import travelagency.dao.ContractDao;
import travelagency.dao.CountryDao;
import travelagency.dao.DaoContext;
import travelagency.dao.HotelDao;
import travelagency.dao.TourDao;
import travelagency.dao.UserDao;

/** Набор JDBC-реализаций DAO, работающих через один источник соединений. */
public final class JdbcDaoContext implements DaoContext {

    private final UserDao users;
    private final ClientDao clients;
    private final CountryDao countries;
    private final HotelDao hotels;
    private final TourDao tours;
    private final BookingDao bookings;
    private final ContractDao contracts;

    public JdbcDaoContext(ConnectionSource source) {
        this.users = new JdbcUserDao(source);
        this.clients = new JdbcClientDao(source);
        this.countries = new JdbcCountryDao(source);
        this.hotels = new JdbcHotelDao(source);
        this.tours = new JdbcTourDao(source);
        this.bookings = new JdbcBookingDao(source);
        this.contracts = new JdbcContractDao(source);
    }

    @Override
    public UserDao users() {
        return users;
    }

    @Override
    public ClientDao clients() {
        return clients;
    }

    @Override
    public CountryDao countries() {
        return countries;
    }

    @Override
    public HotelDao hotels() {
        return hotels;
    }

    @Override
    public TourDao tours() {
        return tours;
    }

    @Override
    public BookingDao bookings() {
        return bookings;
    }

    @Override
    public ContractDao contracts() {
        return contracts;
    }
}
