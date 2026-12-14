package travelagency.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.MaintenanceResult;
import travelagency.dto.NewBookingRequest;
import travelagency.exception.AccessDeniedException;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.TravelAgencyException;
import travelagency.exception.ValidationException;
import travelagency.model.Booking;
import travelagency.model.BookingStatus;
import travelagency.model.Client;
import travelagency.model.ContractStatus;
import travelagency.model.Hotel;
import travelagency.model.Role;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.security.UserSession;
import travelagency.service.impl.BookingServiceImpl;
import travelagency.service.impl.DefaultPricingService;
import travelagency.stub.InMemoryDatabase;
import travelagency.stub.TestData;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    private InMemoryDatabase db;
    private BookingServiceImpl service;
    private UserSession manager;
    private Hotel hotel;
    private Tour tour;
    private Client client;

    @BeforeEach
    void setUp() {
        db = new InMemoryDatabase();
        service = new BookingServiceImpl(db, db.bookings(), db.tours(), new DefaultPricingService(),
                Duration.ofHours(48), TestData.CLOCK);
        manager = TestData.session(db, Role.MANAGER);
        hotel = TestData.hotel(db);
        tour = TestData.tour(db, hotel, 10);
        client = TestData.client(db, 1);
    }

    private int seatsLeft(long tourId) {
        return db.tours().findById(tourId).orElseThrow().seatsAvailable();
    }

    @Test
    @DisplayName("Оформление: места заняты, создан договор-черновик, статус «Оформлена»")
    void createReservesSeatsAndCreatesContract() {
        BookingView view = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 2));
        assertEquals(BookingStatus.NEW, view.status());
        assertEquals(new BigDecimal("2000.00"), view.totalPrice());
        assertEquals("CT-2026-000001", view.contractNumber());
        assertEquals(ContractStatus.DRAFT, view.contractStatus());
        assertEquals(8, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Для группы от 4 человек применяется скидка")
    void groupDiscountApplied() {
        BookingView view = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 4));
        assertEquals(new BigDecimal("3800.00"), view.totalPrice());
        assertEquals(0, view.discountPercent().compareTo(new BigDecimal("5")));
    }

    @Test
    @DisplayName("Нельзя оформить больше туристов, чем осталось мест")
    void notEnoughSeats() {
        service.create(manager, new NewBookingRequest(tour.id(), client.id(), 8));
        Client other = TestData.client(db, 2);
        assertThrows(BusinessRuleException.class,
                () -> service.create(manager, new NewBookingRequest(tour.id(), other.id(), 3)));
        assertEquals(2, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Количество туристов должно быть от 1 до 10")
    void invalidPersonsCount() {
        assertThrows(ValidationException.class,
                () -> service.create(manager, new NewBookingRequest(tour.id(), client.id(), 0)));
        assertThrows(ValidationException.class,
                () -> service.create(manager, new NewBookingRequest(tour.id(), client.id(), 11)));
    }

    @Test
    @DisplayName("Нельзя оформить путёвку на тур, который уже начался")
    void tourAlreadyStarted() {
        Tour started = db.tours().insert(new Tour(0, hotel.id(), LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10),
                new BigDecimal("500.00"), 5, 5, TourStatus.ACTIVE));
        assertThrows(BusinessRuleException.class,
                () -> service.create(manager, new NewBookingRequest(started.id(), client.id(), 1)));
    }

    @Test
    @DisplayName("Нельзя оформить путёвку на отменённый тур")
    void cancelledTour() {
        Tour cancelled = db.tours().insert(new Tour(0, hotel.id(), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 8),
                new BigDecimal("500.00"), 5, 5, TourStatus.CANCELLED));
        assertThrows(BusinessRuleException.class,
                () -> service.create(manager, new NewBookingRequest(cancelled.id(), client.id(), 1)));
    }

    @Test
    @DisplayName("У клиента не может быть двух действующих путёвок на один тур")
    void duplicateActiveBooking() {
        service.create(manager, new NewBookingRequest(tour.id(), client.id(), 1));
        assertThrows(BusinessRuleException.class,
                () -> service.create(manager, new NewBookingRequest(tour.id(), client.id(), 1)));
    }

    @Test
    @DisplayName("При сбое на последнем шаге транзакция откатывается: места не теряются")
    void transactionRollsBackOnFailure() {
        db.failOnContractInsert = true;
        assertThrows(TravelAgencyException.class,
                () -> service.create(manager, new NewBookingRequest(tour.id(), client.id(), 3)));
        assertEquals(10, seatsLeft(tour.id()));
        assertEquals(0, db.bookings().search(BookingSearchCriteria.none()).total());
    }

    @Test
    @DisplayName("Оплата: путёвка -> «Оплачена», договор -> «Подписан»")
    void payUpdatesBookingAndContract() {
        BookingView created = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 2));
        BookingView paid = service.pay(manager, created.id());
        assertEquals(BookingStatus.PAID, paid.status());
        assertEquals(ContractStatus.SIGNED, paid.contractStatus());
        assertEquals(LocalDate.of(2026, 12, 3),
                db.contracts().findByBookingId(created.id()).orElseThrow().signedDate());
    }

    @Test
    @DisplayName("Повторная оплата запрещена")
    void payTwiceRejected() {
        BookingView created = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 1));
        service.pay(manager, created.id());
        assertThrows(BusinessRuleException.class, () -> service.pay(manager, created.id()));
    }

    @Test
    @DisplayName("Отмена: места возвращаются в тур, договор расторгается")
    void cancelReturnsSeats() {
        BookingView created = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 3));
        assertEquals(7, seatsLeft(tour.id()));
        BookingView cancelled = service.cancel(manager, created.id());
        assertEquals(BookingStatus.CANCELLED, cancelled.status());
        assertEquals(ContractStatus.TERMINATED, cancelled.contractStatus());
        assertEquals(10, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Оплаченную путёвку тоже можно отменить, места возвращаются")
    void cancelPaidBooking() {
        BookingView created = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 2));
        service.pay(manager, created.id());
        service.cancel(manager, created.id());
        assertEquals(10, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Повторная отмена и оплата отменённой путёвки запрещены")
    void cancelledBookingIsFinal() {
        BookingView created = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 2));
        service.cancel(manager, created.id());
        assertThrows(BusinessRuleException.class, () -> service.cancel(manager, created.id()));
        assertThrows(BusinessRuleException.class, () -> service.pay(manager, created.id()));
        assertEquals(10, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Без входа в систему путёвку оформить нельзя")
    void anonymousCannotBook() {
        assertThrows(AccessDeniedException.class,
                () -> service.create(null, new NewBookingRequest(tour.id(), client.id(), 1)));
    }

    @Test
    @DisplayName("Автоотмена: неоплаченная путёвка старше 48 часов отменяется, места возвращаются")
    void maintenanceCancelsStaleUnpaidBookings() {
        BookingView fresh = service.create(manager, new NewBookingRequest(tour.id(), client.id(), 2));
        MaintenanceResult early = service.runMaintenance(TestData.now().plusHours(47));
        assertEquals(0, early.cancelledBookings());

        MaintenanceResult late = service.runMaintenance(TestData.now().plusHours(49));
        assertEquals(1, late.cancelledBookings());
        assertEquals(BookingStatus.CANCELLED, db.bookings().findById(fresh.id()).orElseThrow().status());
        assertEquals(10, seatsLeft(tour.id()));
    }

    @Test
    @DisplayName("Автозавершение: оплаченная путёвка и тур в прошлом переходят в «Завершён»")
    void maintenanceCompletesFinishedTours() {
        Tour past = db.tours().insert(new Tour(0, hotel.id(), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 10),
                new BigDecimal("700.00"), 5, 4, TourStatus.ACTIVE));
        Booking paid = db.bookings().insert(new Booking(0, past.id(), client.id(), manager.userId(), 1,
                BigDecimal.ZERO, new BigDecimal("700.00"), BookingStatus.PAID, TestData.now().minusDays(40),
                TestData.now().minusDays(39)));
        MaintenanceResult result = service.runMaintenance(TestData.now());
        assertEquals(1, result.completedBookings());
        assertEquals(1, result.completedTours());
        assertEquals(BookingStatus.COMPLETED, db.bookings().findById(paid.id()).orElseThrow().status());
        assertEquals(TourStatus.COMPLETED, db.tours().findById(past.id()).orElseThrow().status());
    }

    @Test
    @DisplayName("Конкурентное бронирование: мест не продаётся больше, чем есть")
    void concurrentBookingsNeverOversell() throws Exception {
        Tour small = TestData.tour(db, hotel, 5);
        int attempts = 16;
        List<Client> clients = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            clients.add(db.clients().insert(new Client(0, "Клиент", "MP20000" + (10 + i), "+375291112200",
                    "c" + i + "@mail.com", TestData.now())));
        }
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (Client c : clients) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    service.create(manager, new NewBookingRequest(small.id(), c.id(), 1));
                    success.incrementAndGet();
                } catch (BusinessRuleException e) {
                    rejected.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertEquals(5, success.get());
        assertEquals(attempts - 5, rejected.get());
        assertEquals(0, seatsLeft(small.id()));
        assertTrue(db.bookings().search(BookingSearchCriteria.none().withPageSize(0, 100)).total() == 5);
    }
}
