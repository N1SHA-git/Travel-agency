package travelagency.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dto.Page;
import travelagency.dto.TourForm;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourView;
import travelagency.exception.AccessDeniedException;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.ValidationException;
import travelagency.model.Hotel;
import travelagency.model.Role;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.security.UserSession;
import travelagency.service.impl.TourServiceImpl;
import travelagency.stub.InMemoryDatabase;
import travelagency.stub.TestData;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TourServiceTest {

    private InMemoryDatabase db;
    private TourService service;
    private UserSession admin;
    private UserSession manager;
    private Hotel hotel;

    @BeforeEach
    void setUp() {
        db = new InMemoryDatabase();
        service = new TourServiceImpl(db.tours(), db.hotels(), db, TestData.CLOCK);
        admin = TestData.session(db, Role.ADMIN);
        manager = TestData.session(db, Role.MANAGER);
        hotel = TestData.hotel(db);
    }

    private TourForm newForm(LocalDate start, LocalDate end, String price, int seats) {
        return new TourForm(null, hotel.id(), start, end, new BigDecimal(price), seats, null);
    }

    @Test
    @DisplayName("Администратор создаёт тур: свободных мест столько же, сколько всего")
    void adminCreatesTour() {
        TourView view = service.create(admin, newForm(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 8), "1200.50", 20));
        assertEquals(20, view.seatsAvailable());
        assertEquals(TourStatus.ACTIVE, view.status());
        assertEquals(new BigDecimal("1200.50"), view.price());
    }

    @Test
    @DisplayName("Менеджер не может создавать туры")
    void managerCannotCreate() {
        assertThrows(AccessDeniedException.class, () ->
                service.create(manager, newForm(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 8), "1000", 10)));
    }

    @Test
    @DisplayName("Дата окончания раньше даты начала - ошибка валидации")
    void endBeforeStart() {
        assertThrows(ValidationException.class, () ->
                service.create(admin, newForm(LocalDate.of(2027, 2, 8), LocalDate.of(2027, 2, 1), "1000", 10)));
    }

    @Test
    @DisplayName("Нельзя создать тур с датой начала в прошлом")
    void startInPast() {
        assertThrows(ValidationException.class, () ->
                service.create(admin, newForm(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 8), "1000", 10)));
    }

    @Test
    @DisplayName("Цена должна быть положительной и не более двух знаков после запятой")
    void invalidPrice() {
        assertThrows(ValidationException.class, () ->
                service.create(admin, newForm(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 8), "-5", 10)));
        assertThrows(ValidationException.class, () ->
                service.create(admin, newForm(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 8), "10.123", 10)));
    }

    @Test
    @DisplayName("Нельзя уменьшить число мест ниже уже занятого")
    void cannotReduceSeatsBelowBooked() {
        Tour tour = TestData.tour(db, hotel, 10);
        db.tours().updateSeatsAvailable(tour.id(), 4); // занято 6 мест
        TourForm form = new TourForm(tour.id(), hotel.id(), tour.startDate(), tour.endDate(), tour.price(), 5, TourStatus.ACTIVE);
        assertThrows(BusinessRuleException.class, () -> service.update(admin, form));
    }

    @Test
    @DisplayName("Изменение общего числа мест пересчитывает свободные")
    void updateRecalculatesAvailableSeats() {
        Tour tour = TestData.tour(db, hotel, 10);
        db.tours().updateSeatsAvailable(tour.id(), 4); // занято 6
        TourForm form = new TourForm(tour.id(), hotel.id(), tour.startDate(), tour.endDate(), tour.price(), 15, TourStatus.ACTIVE);
        TourView updated = service.update(admin, form);
        assertEquals(15, updated.seatsTotal());
        assertEquals(9, updated.seatsAvailable());
    }

    @Test
    @DisplayName("Нельзя отменить тур, по которому есть путёвки")
    void cannotCancelTourWithBookings() {
        Tour tour = TestData.tour(db, hotel, 10);
        db.tours().updateSeatsAvailable(tour.id(), 8);
        TourForm form = new TourForm(tour.id(), hotel.id(), tour.startDate(), tour.endDate(), tour.price(), 10, TourStatus.CANCELLED);
        assertThrows(BusinessRuleException.class, () -> service.update(admin, form));
    }

    @Test
    @DisplayName("Поиск: фильтр «только со свободными местами» и пагинация")
    void searchFiltersAndPaging() {
        TestData.tour(db, hotel, 10);
        Tour soldOut = TestData.tour(db, hotel, 3);
        db.tours().updateSeatsAvailable(soldOut.id(), 0);
        Page<TourView> all = service.search(manager, TourSearchCriteria.none());
        assertEquals(2, all.total());
        TourSearchCriteria onlyFree = new TourSearchCriteria(null, null, null, null, null, null, true, null, null, 0, 1);
        Page<TourView> free = service.search(manager, onlyFree);
        assertEquals(1, free.total());
        assertEquals(1, free.items().size());
    }

    @Test
    @DisplayName("Минимальная цена больше максимальной - ошибка валидации")
    void priceRangeValidation() {
        TourSearchCriteria bad = new TourSearchCriteria(null, null, null, null, new BigDecimal("900"),
                new BigDecimal("100"), false, null, null, 0, 10);
        assertThrows(ValidationException.class, () -> service.search(manager, bad));
    }

    @Test
    @DisplayName("Нельзя удалить тур, по которому есть путёвки")
    void cannotDeleteTourWithBookings() {
        Tour tour = TestData.tour(db, hotel, 10);
        var client = TestData.client(db, 1);
        db.bookings().insert(new travelagency.model.Booking(0, tour.id(), client.id(), manager.userId(), 1,
                BigDecimal.ZERO, new BigDecimal("1000.00"), travelagency.model.BookingStatus.NEW, TestData.now(), null));
        assertThrows(BusinessRuleException.class, () -> service.delete(admin, tour.id()));
    }
}
