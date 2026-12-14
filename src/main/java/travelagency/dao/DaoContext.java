package travelagency.dao;

/**
 * Набор DAO, привязанных к одной транзакции. Передаётся в блок кода,
 * который выполняется внутри {@link TransactionRunner#execute}.
 */
public interface DaoContext {

    UserDao users();

    ClientDao clients();

    CountryDao countries();

    HotelDao hotels();

    TourDao tours();

    BookingDao bookings();

    ContractDao contracts();
}
