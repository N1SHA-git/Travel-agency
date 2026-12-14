package travelagency.service.impl;

import travelagency.dao.BookingDao;
import travelagency.dao.DaoContext;
import travelagency.dao.TourDao;
import travelagency.dao.TransactionRunner;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.MaintenanceResult;
import travelagency.dto.NewBookingRequest;
import travelagency.dto.Page;
import travelagency.dto.PriceQuote;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.EntityNotFoundException;
import travelagency.model.Booking;
import travelagency.model.BookingStatus;
import travelagency.model.Contract;
import travelagency.model.ContractStatus;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.BookingService;
import travelagency.service.MaintenanceService;
import travelagency.service.PricingService;
import travelagency.validation.Validators;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Бизнес-логика путёвок.
 *
 * <p>Защита от гонки данных (два менеджера бронируют последнее место) - в два уровня:
 * <ol>
 *   <li>{@link ReentrantLock} на конкретный тур внутри приложения;</li>
 *   <li>{@code SELECT ... FOR UPDATE} строки тура внутри транзакции БД.</li>
 * </ol>
 * Составные операции (оформление, оплата, отмена) выполняются в одной JDBC-транзакции.
 */
public final class BookingServiceImpl implements BookingService, MaintenanceService {

    private static final Logger LOG = Logger.getLogger(BookingServiceImpl.class.getName());
    static final int MAX_PERSONS = 10;

    private final TransactionRunner transactions;
    private final BookingDao bookings;
    private final TourDao tours;
    private final PricingService pricing;
    private final Duration unpaidTtl;
    private final Clock clock;
    /** Блокировки по идентификатору тура. Состояние принадлежит экземпляру сервиса, а не классу. */
    private final ConcurrentMap<Long, ReentrantLock> tourLocks = new ConcurrentHashMap<>();

    public BookingServiceImpl(TransactionRunner transactions, BookingDao bookings, TourDao tours,
                              PricingService pricing, Duration unpaidTtl, Clock clock) {
        this.transactions = transactions;
        this.bookings = bookings;
        this.tours = tours;
        this.pricing = pricing;
        this.unpaidTtl = unpaidTtl;
        this.clock = clock;
    }

    @Override
    public Page<BookingView> search(UserSession actor, BookingSearchCriteria criteria) {
        AccessGuard.requireAuthenticated(actor);
        if (criteria.createdFrom() != null && criteria.createdTo() != null
                && criteria.createdFrom().isAfter(criteria.createdTo())) {
            throw new travelagency.exception.ValidationException("Начало периода не может быть позже его окончания");
        }
        return bookings.search(criteria);
    }

    @Override
    public PriceQuote quote(UserSession actor, long tourId, int personsCount) {
        AccessGuard.requireAuthenticated(actor);
        Validators.requireRange("Количество человек", personsCount, 1, MAX_PERSONS);
        Tour tour = tours.findById(tourId).orElseThrow(() -> new EntityNotFoundException("Тур", tourId));
        return pricing.quote(tour.price(), personsCount, tour.startDate(), LocalDate.now(clock));
    }

    @Override
    public BookingView create(UserSession actor, NewBookingRequest request) {
        AccessGuard.requireAuthenticated(actor);
        Validators.requireRange("Количество человек", request.personsCount(), 1, MAX_PERSONS);

        ReentrantLock lock = lockFor(request.tourId());
        lock.lock();
        try {
            long bookingId = transactions.execute(ctx -> createInTransaction(ctx, actor, request));
            LOG.info("Оформлена путёвка id=" + bookingId + ", менеджер: " + actor.username());
            return view(bookingId);
        } finally {
            lock.unlock();
        }
    }

    private long createInTransaction(DaoContext ctx, UserSession actor, NewBookingRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();

        // 1. Блокируем строку тура и проверяем правила
        Tour tour = ctx.tours().findByIdForUpdate(request.tourId())
                .orElseThrow(() -> new EntityNotFoundException("Тур", request.tourId()));
        if (tour.status() != TourStatus.ACTIVE) {
            throw new BusinessRuleException("Тур недоступен для бронирования (статус: " + tour.status() + ")");
        }
        if (!tour.startDate().isAfter(today)) {
            throw new BusinessRuleException("Тур уже начался или завершён, оформить путёвку нельзя");
        }
        if (tour.seatsAvailable() < request.personsCount()) {
            throw new BusinessRuleException("Недостаточно свободных мест. Осталось: " + tour.seatsAvailable());
        }
        ctx.clients().findById(request.clientId())
                .orElseThrow(() -> new EntityNotFoundException("Клиент", request.clientId()));
        if (ctx.bookings().existsActiveForClientAndTour(request.clientId(), request.tourId())) {
            throw new BusinessRuleException("У клиента уже есть действующая путёвка на этот тур");
        }

        // 2. Считаем стоимость, занимаем места, создаём путёвку и договор
        PriceQuote quote = pricing.quote(tour.price(), request.personsCount(), tour.startDate(), today);
        ctx.tours().updateSeatsAvailable(tour.id(), tour.seatsAvailable() - request.personsCount());
        Booking booking = ctx.bookings().insert(new Booking(0, tour.id(), request.clientId(), actor.userId(),
                request.personsCount(), quote.discountPercent(), quote.totalPrice(), BookingStatus.NEW, now, null));
        ctx.contracts().insert(new Contract(0, booking.id(), contractNumber(booking.id(), now),
                quote.totalPrice(), ContractStatus.DRAFT, null, now));
        return booking.id();
    }

    @Override
    public BookingView pay(UserSession actor, long bookingId) {
        AccessGuard.requireAuthenticated(actor);
        LocalDateTime now = LocalDateTime.now(clock);
        transactions.executeVoid(ctx -> {
            Booking booking = ctx.bookings().findByIdForUpdate(bookingId)
                    .orElseThrow(() -> new EntityNotFoundException("Путёвка", bookingId));
            requireTransition(booking.status(), BookingStatus.PAID);
            Contract contract = ctx.contracts().findByBookingId(bookingId)
                    .orElseThrow(() -> new EntityNotFoundException("Договор путёвки", bookingId));
            ctx.bookings().updateStatus(bookingId, BookingStatus.PAID, now);
            ctx.contracts().updateStatus(contract.id(), ContractStatus.SIGNED, now.toLocalDate());
        });
        LOG.info("Путёвка id=" + bookingId + " оплачена, менеджер: " + actor.username());
        return view(bookingId);
    }

    @Override
    public BookingView cancel(UserSession actor, long bookingId) {
        AccessGuard.requireAuthenticated(actor);
        return cancelInternal(bookingId, "менеджер " + actor.username());
    }

    @Override
    public MaintenanceResult runMaintenance(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        int cancelled = 0;
        for (Long id : bookings.findUnpaidCreatedBefore(now.minus(unpaidTtl))) {
            try {
                cancelInternal(id, "автоматическая отмена: путёвка не оплачена в срок");
                cancelled++;
            } catch (BusinessRuleException | EntityNotFoundException e) {
                LOG.log(Level.WARNING, "Не удалось автоматически отменить путёвку " + id + ": " + e.getMessage());
            }
        }
        int[] finished = transactions.execute(ctx -> new int[]{
                ctx.bookings().completePaidForFinishedTours(today),
                ctx.tours().markFinishedTours(today)});
        MaintenanceResult result = new MaintenanceResult(cancelled, finished[0], finished[1]);
        if (result.hasChanges()) {
            LOG.info("Обслуживание: отменено неоплаченных путёвок - " + cancelled
                    + ", завершено путёвок - " + finished[0] + ", завершено туров - " + finished[1]);
        }
        return result;
    }

    private BookingView cancelInternal(long bookingId, String initiator) {
        Booking snapshot = bookings.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Путёвка", bookingId));
        ReentrantLock lock = lockFor(snapshot.tourId());
        lock.lock();
        try {
            transactions.executeVoid(ctx -> {
                // Порядок блокировок одинаков везде: сначала тур, потом путёвка
                Tour tour = ctx.tours().findByIdForUpdate(snapshot.tourId())
                        .orElseThrow(() -> new EntityNotFoundException("Тур", snapshot.tourId()));
                Booking current = ctx.bookings().findByIdForUpdate(bookingId)
                        .orElseThrow(() -> new EntityNotFoundException("Путёвка", bookingId));
                requireTransition(current.status(), BookingStatus.CANCELLED);
                Contract contract = ctx.contracts().findByBookingId(bookingId)
                        .orElseThrow(() -> new EntityNotFoundException("Договор путёвки", bookingId));
                ctx.bookings().updateStatus(bookingId, BookingStatus.CANCELLED, null);
                ctx.tours().updateSeatsAvailable(tour.id(), tour.seatsAvailable() + current.personsCount());
                ctx.contracts().updateStatus(contract.id(), ContractStatus.TERMINATED, null);
            });
        } finally {
            lock.unlock();
        }
        LOG.info("Путёвка id=" + bookingId + " отменена, инициатор: " + initiator);
        return view(bookingId);
    }

    private static void requireTransition(BookingStatus from, BookingStatus to) {
        if (!from.canTransitionTo(to)) {
            throw new BusinessRuleException("Недопустимый переход статуса путёвки: «" + from + "» -> «" + to + "»");
        }
    }

    private ReentrantLock lockFor(long tourId) {
        return tourLocks.computeIfAbsent(tourId, id -> new ReentrantLock());
    }

    private BookingView view(long bookingId) {
        return bookings.findViewById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Путёвка", bookingId));
    }

    static String contractNumber(long bookingId, LocalDateTime now) {
        return String.format("CT-%d-%06d", now.getYear(), bookingId);
    }
}
