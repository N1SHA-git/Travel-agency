package travelagency.stub;

import travelagency.model.Client;
import travelagency.model.Country;
import travelagency.model.Hotel;
import travelagency.model.Role;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.model.User;
import travelagency.security.UserSession;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Фабрика тестовых данных. «Сегодня» в тестах - 3 декабря 2026 года. */
public final class TestData {

    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);

    private TestData() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(CLOCK);
    }

    public static Hotel hotel(InMemoryDatabase db) {
        Country country = db.countries().insert(new Country(0, "Турция", "TR"));
        return db.hotels().insert(new Hotel(0, country.id(), "Belek Palace", "Белек", 5));
    }

    /** Тур через 48 дней после «сегодня» (до 60 дней - скидка раннего бронирования не действует). */
    public static Tour tour(InMemoryDatabase db, Hotel hotel, int seats) {
        return db.tours().insert(new Tour(0, hotel.id(), LocalDate.of(2027, 1, 20), LocalDate.of(2027, 1, 27),
                new BigDecimal("1000.00"), seats, seats, TourStatus.ACTIVE));
    }

    public static Client client(InMemoryDatabase db, int number) {
        return db.clients().insert(new Client(0, "Клиент Номер" + number, "MP100000" + number, "+37529111223" + number,
                "client" + number + "@mail.com", now()));
    }

    public static UserSession session(InMemoryDatabase db, Role role) {
        User user = db.users().insert(new User(0, role.name().toLowerCase() + db.users().findAll().size(),
                "Тестовый " + role, role, "hash", "salt", now()));
        return new UserSession(user.id(), user.username(), user.fullName(), role);
    }
}
