package travelagency.stub;

import travelagency.dao.BookingDao;
import travelagency.dao.ClientDao;
import travelagency.dao.ContractDao;
import travelagency.dao.CountryDao;
import travelagency.dao.DaoContext;
import travelagency.dao.HotelDao;
import travelagency.dao.TourDao;
import travelagency.dao.TransactionRunner;
import travelagency.dao.UserDao;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.ContractView;
import travelagency.dto.Page;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourView;
import travelagency.exception.DataAccessException;
import travelagency.model.Booking;
import travelagency.model.BookingStatus;
import travelagency.model.Client;
import travelagency.model.Contract;
import travelagency.model.ContractStatus;
import travelagency.model.Country;
import travelagency.model.Hotel;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Ручная заглушка (stub) базы данных для модульных тестов сервисов: все таблицы - в памяти.
 * Реализует и набор DAO, и TransactionRunner: при исключении в транзакции данные откатываются
 * к снимку, сделанному перед её началом (имитация rollback). Все операции синхронизированы,
 * поэтому имитируется «серийное» выполнение транзакций.
 */
public final class InMemoryDatabase implements DaoContext, TransactionRunner {

    private Map<Long, User> users = new TreeMap<>();
    private Map<Long, Client> clients = new TreeMap<>();
    private Map<Long, Country> countries = new TreeMap<>();
    private Map<Long, Hotel> hotels = new TreeMap<>();
    private Map<Long, Tour> tours = new TreeMap<>();
    private Map<Long, Booking> bookings = new TreeMap<>();
    private Map<Long, Contract> contracts = new TreeMap<>();
    private final Map<String, Long> sequences = new HashMap<>();

    /** Если true - вставка договора завершается ошибкой (для проверки отката транзакции). */
    public volatile boolean failOnContractInsert;

    private final UserDao userDao = new Users();
    private final ClientDao clientDao = new Clients();
    private final CountryDao countryDao = new Countries();
    private final HotelDao hotelDao = new Hotels();
    private final TourDao tourDao = new Tours();
    private final BookingDao bookingDao = new Bookings();
    private final ContractDao contractDao = new Contracts();

    private synchronized long next(String table) {
        long value = sequences.merge(table, 1L, Long::sum);
        return value;
    }

    // ---------- DaoContext ----------
    @Override public UserDao users() { return userDao; }
    @Override public ClientDao clients() { return clientDao; }
    @Override public CountryDao countries() { return countryDao; }
    @Override public HotelDao hotels() { return hotelDao; }
    @Override public TourDao tours() { return tourDao; }
    @Override public BookingDao bookings() { return bookingDao; }
    @Override public ContractDao contracts() { return contractDao; }

    // ---------- TransactionRunner ----------
    @Override
    public synchronized <T> T execute(TransactionalWork<T> work) {
        Map<Long, User> u = new TreeMap<>(users);
        Map<Long, Client> cl = new TreeMap<>(clients);
        Map<Long, Tour> t = new TreeMap<>(tours);
        Map<Long, Booking> b = new TreeMap<>(bookings);
        Map<Long, Contract> k = new TreeMap<>(contracts);
        try {
            return work.run(this);
        } catch (RuntimeException e) {
            users = u;
            clients = cl;
            tours = t;
            bookings = b;
            contracts = k;
            throw e;
        }
    }

    // ---------- DAO implementations ----------
    private final class Users implements UserDao {
        @Override public synchronized Optional<User> findByUsername(String username) {
            return users.values().stream().filter(x -> x.username().equals(username)).findFirst();
        }
        @Override public synchronized Optional<User> findById(long id) { return Optional.ofNullable(users.get(id)); }
        @Override public synchronized List<User> findAll() { return new ArrayList<>(users.values()); }
        @Override public synchronized User insert(User x) {
            User saved = new User(next("users"), x.username(), x.fullName(), x.role(), x.passwordHash(),
                    x.passwordSalt(), x.createdAt());
            users.put(saved.id(), saved);
            return saved;
        }
    }

    private final class Clients implements ClientDao {
        @Override public synchronized Optional<Client> findById(long id) { return Optional.ofNullable(clients.get(id)); }
        @Override public synchronized List<Client> search(String text) {
            String q = text == null ? "" : text.toLowerCase(Locale.ROOT);
            return clients.values().stream()
                    .filter(c -> c.fullName().toLowerCase(Locale.ROOT).contains(q)
                            || c.phone().contains(q) || c.passportNumber().toLowerCase(Locale.ROOT).contains(q))
                    .sorted(Comparator.comparing(Client::fullName)).toList();
        }
        @Override public synchronized Optional<Client> findByPassport(String passport) {
            return clients.values().stream().filter(c -> c.passportNumber().equals(passport)).findFirst();
        }
        @Override public synchronized Client insert(Client c) {
            Client saved = new Client(next("clients"), c.fullName(), c.passportNumber(), c.phone(), c.email(), c.createdAt());
            clients.put(saved.id(), saved);
            return saved;
        }
        @Override public synchronized void update(Client c) { clients.put(c.id(), c); }
        @Override public synchronized void delete(long id) {
            boolean used = bookings.values().stream().anyMatch(b -> b.clientId() == id);
            if (used) {
                throw new DataAccessException("FK violation", "23503", null);
            }
            clients.remove(id);
        }
    }

    private final class Countries implements CountryDao {
        @Override public synchronized List<Country> findAll() { return new ArrayList<>(countries.values()); }
        @Override public synchronized Optional<Country> findById(long id) { return Optional.ofNullable(countries.get(id)); }
        @Override public synchronized Country insert(Country c) {
            boolean duplicate = countries.values().stream()
                    .anyMatch(x -> x.name().equals(c.name()) || x.isoCode().equals(c.isoCode()));
            if (duplicate) {
                throw new DataAccessException("unique violation", "23505", null);
            }
            Country saved = new Country(next("countries"), c.name(), c.isoCode());
            countries.put(saved.id(), saved);
            return saved;
        }
    }

    private final class Hotels implements HotelDao {
        @Override public synchronized List<Hotel> findByCountry(Long countryId) {
            return hotels.values().stream().filter(h -> countryId == null || h.countryId() == countryId).toList();
        }
        @Override public synchronized Optional<Hotel> findById(long id) { return Optional.ofNullable(hotels.get(id)); }
        @Override public synchronized Hotel insert(Hotel h) {
            Hotel saved = new Hotel(next("hotels"), h.countryId(), h.name(), h.city(), h.stars());
            hotels.put(saved.id(), saved);
            return saved;
        }
    }

    private final class Tours implements TourDao {
        @Override public synchronized Optional<Tour> findById(long id) { return Optional.ofNullable(tours.get(id)); }
        @Override public synchronized Optional<Tour> findByIdForUpdate(long id) { return findById(id); }
        @Override public synchronized Optional<TourView> findViewById(long id) {
            return Optional.ofNullable(tours.get(id)).map(InMemoryDatabase.this::tourView);
        }
        @Override public synchronized Page<TourView> search(TourSearchCriteria c) {
            String text = c.hotelText() == null ? "" : c.hotelText().toLowerCase(Locale.ROOT);
            List<TourView> all = tours.values().stream().map(InMemoryDatabase.this::tourView)
                    .filter(v -> c.countryId() == null || hotels.get(v.hotelId()).countryId() == c.countryId())
                    .filter(v -> v.hotel().toLowerCase(Locale.ROOT).contains(text)
                            || v.city().toLowerCase(Locale.ROOT).contains(text))
                    .filter(v -> c.minPrice() == null || v.price().compareTo(c.minPrice()) >= 0)
                    .filter(v -> c.maxPrice() == null || v.price().compareTo(c.maxPrice()) <= 0)
                    .filter(v -> !c.onlyAvailable() || (v.seatsAvailable() > 0 && v.status() == TourStatus.ACTIVE))
                    .sorted(Comparator.comparing(TourView::startDate).thenComparing(TourView::id)).toList();
            int from = Math.min(c.page() * c.pageSize(), all.size());
            int to = Math.min(from + c.pageSize(), all.size());
            return new Page<>(all.subList(from, to), all.size(), c.page(), c.pageSize());
        }
        @Override public synchronized Tour insert(Tour t) {
            Tour saved = new Tour(next("tours"), t.hotelId(), t.startDate(), t.endDate(), t.price(),
                    t.seatsTotal(), t.seatsAvailable(), t.status());
            tours.put(saved.id(), saved);
            return saved;
        }
        @Override public synchronized void update(Tour t) { tours.put(t.id(), t); }
        @Override public synchronized void updateSeatsAvailable(long id, int seats) {
            Tour t = tours.get(id);
            tours.put(id, new Tour(t.id(), t.hotelId(), t.startDate(), t.endDate(), t.price(), t.seatsTotal(),
                    seats, t.status()));
        }
        @Override public synchronized void delete(long id) {
            if (bookings.values().stream().anyMatch(b -> b.tourId() == id)) {
                throw new DataAccessException("FK violation", "23503", null);
            }
            tours.remove(id);
        }
        @Override public synchronized int markFinishedTours(LocalDate today) {
            int n = 0;
            for (Tour t : new ArrayList<>(tours.values())) {
                if (t.status() == TourStatus.ACTIVE && t.endDate().isBefore(today)) {
                    tours.put(t.id(), new Tour(t.id(), t.hotelId(), t.startDate(), t.endDate(), t.price(),
                            t.seatsTotal(), t.seatsAvailable(), TourStatus.COMPLETED));
                    n++;
                }
            }
            return n;
        }
    }

    private final class Bookings implements BookingDao {
        @Override public synchronized Optional<Booking> findById(long id) { return Optional.ofNullable(bookings.get(id)); }
        @Override public synchronized Optional<Booking> findByIdForUpdate(long id) { return findById(id); }
        @Override public synchronized Optional<BookingView> findViewById(long id) {
            return Optional.ofNullable(bookings.get(id)).map(InMemoryDatabase.this::bookingView);
        }
        @Override public synchronized Page<BookingView> search(BookingSearchCriteria c) {
            List<BookingView> all = bookings.values().stream().map(InMemoryDatabase.this::bookingView)
                    .filter(v -> c.status() == null || v.status() == c.status())
                    .sorted(Comparator.comparing(BookingView::id).reversed()).toList();
            int from = Math.min(c.page() * c.pageSize(), all.size());
            int to = Math.min(from + c.pageSize(), all.size());
            return new Page<>(all.subList(from, to), all.size(), c.page(), c.pageSize());
        }
        @Override public synchronized Booking insert(Booking b) {
            Booking saved = new Booking(next("bookings"), b.tourId(), b.clientId(), b.managerId(),
                    b.personsCount(), b.discountPercent(), b.totalPrice(), b.status(), b.createdAt(), b.paidAt());
            bookings.put(saved.id(), saved);
            return saved;
        }
        @Override public synchronized void updateStatus(long id, BookingStatus status, LocalDateTime paidAt) {
            Booking b = bookings.get(id);
            bookings.put(id, new Booking(b.id(), b.tourId(), b.clientId(), b.managerId(), b.personsCount(),
                    b.discountPercent(), b.totalPrice(), status, b.createdAt(), paidAt != null ? paidAt : b.paidAt()));
        }
        @Override public synchronized boolean existsActiveForClientAndTour(long clientId, long tourId) {
            return bookings.values().stream().anyMatch(b -> b.clientId() == clientId && b.tourId() == tourId
                    && (b.status() == BookingStatus.NEW || b.status() == BookingStatus.PAID));
        }
        @Override public synchronized List<Long> findUnpaidCreatedBefore(LocalDateTime threshold) {
            return bookings.values().stream()
                    .filter(b -> b.status() == BookingStatus.NEW && b.createdAt().isBefore(threshold))
                    .map(Booking::id).toList();
        }
        @Override public synchronized int completePaidForFinishedTours(LocalDate today) {
            int n = 0;
            for (Booking b : new ArrayList<>(bookings.values())) {
                if (b.status() == BookingStatus.PAID && tours.get(b.tourId()).endDate().isBefore(today)) {
                    updateStatus(b.id(), BookingStatus.COMPLETED, null);
                    n++;
                }
            }
            return n;
        }
    }

    private final class Contracts implements ContractDao {
        @Override public synchronized Contract insert(Contract c) {
            if (failOnContractInsert) {
                throw new DataAccessException("Имитация сбоя БД при вставке договора", null);
            }
            Contract saved = new Contract(next("contracts"), c.bookingId(), c.number(), c.amount(), c.status(),
                    c.signedDate(), c.createdAt());
            contracts.put(saved.id(), saved);
            return saved;
        }
        @Override public synchronized Optional<Contract> findByBookingId(long bookingId) {
            return contracts.values().stream().filter(c -> c.bookingId() == bookingId).findFirst();
        }
        @Override public synchronized Optional<ContractView> findViewById(long id) {
            return Optional.ofNullable(contracts.get(id)).map(InMemoryDatabase.this::contractView);
        }
        @Override public synchronized List<ContractView> search(String text) {
            return contracts.values().stream().map(InMemoryDatabase.this::contractView).toList();
        }
        @Override public synchronized void updateStatus(long id, ContractStatus status, LocalDate signedDate) {
            Contract c = contracts.get(id);
            contracts.put(id, new Contract(c.id(), c.bookingId(), c.number(), c.amount(), status,
                    signedDate != null ? signedDate : c.signedDate(), c.createdAt()));
        }
    }

    // ---------- сборка представлений ----------
    private TourView tourView(Tour t) {
        Hotel h = hotels.get(t.hotelId());
        Country c = countries.get(h.countryId());
        return new TourView(t.id(), h.id(), c.name(), h.name(), h.city(), h.stars(), t.startDate(), t.endDate(),
                t.price(), t.seatsTotal(), t.seatsAvailable(), t.status());
    }

    private BookingView bookingView(Booking b) {
        TourView t = tourView(tours.get(b.tourId()));
        Client cl = clients.get(b.clientId());
        User m = users.get(b.managerId());
        Contract k = contracts.values().stream().filter(x -> x.bookingId() == b.id()).findFirst().orElse(null);
        return new BookingView(b.id(), b.tourId(), b.clientId(), cl.fullName(), t.country(), t.hotel(),
                t.startDate(), t.endDate(), b.personsCount(), b.discountPercent(), b.totalPrice(), b.status(),
                m.fullName(), b.createdAt(), k == null ? 0 : k.id(), k == null ? "" : k.number(),
                k == null ? ContractStatus.DRAFT : k.status());
    }

    private ContractView contractView(Contract k) {
        Booking b = bookings.get(k.bookingId());
        TourView t = tourView(tours.get(b.tourId()));
        Client cl = clients.get(b.clientId());
        return new ContractView(k.id(), k.bookingId(), k.number(), cl.fullName(), cl.passportNumber(), t.country(),
                t.hotel(), t.startDate(), t.endDate(), b.personsCount(), k.amount(), k.status(), k.signedDate(),
                k.createdAt());
    }
}
