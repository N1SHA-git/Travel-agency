package travelagency.service.impl;

import travelagency.dao.HotelDao;
import travelagency.dao.TourDao;
import travelagency.dao.TransactionRunner;
import travelagency.dto.Page;
import travelagency.dto.TourForm;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourView;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.DataAccessException;
import travelagency.exception.EntityNotFoundException;
import travelagency.exception.ValidationException;
import travelagency.model.Tour;
import travelagency.model.TourStatus;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.TourService;
import travelagency.validation.Validators;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.logging.Logger;

public final class TourServiceImpl implements TourService {

    private static final Logger LOG = Logger.getLogger(TourServiceImpl.class.getName());
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000");
    private static final int MAX_SEATS = 1000;
    private static final int MAX_PAGE_SIZE = 200;

    private final TourDao tours;
    private final HotelDao hotels;
    private final TransactionRunner transactions;
    private final Clock clock;

    public TourServiceImpl(TourDao tours, HotelDao hotels, TransactionRunner transactions, Clock clock) {
        this.tours = tours;
        this.hotels = hotels;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Override
    public Page<TourView> search(UserSession actor, TourSearchCriteria c) {
        AccessGuard.requireAuthenticated(actor);
        if (c.minPrice() != null && c.maxPrice() != null && c.minPrice().compareTo(c.maxPrice()) > 0) {
            throw new ValidationException("Минимальная цена не может быть больше максимальной");
        }
        if (c.startFrom() != null && c.startTo() != null && c.startFrom().isAfter(c.startTo())) {
            throw new ValidationException("Начало периода не может быть позже его окончания");
        }
        Validators.requireRange("Размер страницы", c.pageSize(), 1, MAX_PAGE_SIZE);
        return tours.search(c);
    }

    @Override
    public TourView create(UserSession actor, TourForm form) {
        AccessGuard.requireAdmin(actor);
        BigDecimal price = validateCommon(form);
        if (!form.startDate().isAfter(LocalDate.now(clock))) {
            throw new ValidationException("Дата начала нового тура должна быть в будущем");
        }
        hotels.findById(form.hotelId()).orElseThrow(() -> new EntityNotFoundException("Отель", form.hotelId()));
        Tour saved = tours.insert(new Tour(0, form.hotelId(), form.startDate(), form.endDate(), price,
                form.seatsTotal(), form.seatsTotal(), TourStatus.ACTIVE));
        LOG.info("Добавлен тур id=" + saved.id() + ", автор: " + actor.username());
        return view(saved.id());
    }

    @Override
    public TourView update(UserSession actor, TourForm form) {
        AccessGuard.requireAdmin(actor);
        if (form.id() == null) {
            throw new ValidationException("Не выбран тур для изменения");
        }
        long id = form.id();
        BigDecimal price = validateCommon(form);
        TourStatus status = form.status() == null ? TourStatus.ACTIVE : form.status();
        hotels.findById(form.hotelId()).orElseThrow(() -> new EntityNotFoundException("Отель", form.hotelId()));

        // Блокируем строку тура, чтобы число занятых мест не изменилось во время пересчёта
        transactions.executeVoid(ctx -> {
            Tour current = ctx.tours().findByIdForUpdate(id)
                    .orElseThrow(() -> new EntityNotFoundException("Тур", id));
            int booked = current.seatsTotal() - current.seatsAvailable();
            if (form.seatsTotal() < booked) {
                throw new BusinessRuleException("Нельзя установить мест меньше, чем уже занято (" + booked + ")");
            }
            if (status != TourStatus.ACTIVE && booked > 0) {
                throw new BusinessRuleException("Нельзя отменить или закрыть тур: по нему есть путёвки ("
                        + booked + " мест). Сначала отмените путёвки.");
            }
            ctx.tours().update(new Tour(id, form.hotelId(), form.startDate(), form.endDate(), price,
                    form.seatsTotal(), form.seatsTotal() - booked, status));
        });
        LOG.info("Изменён тур id=" + id + ", автор: " + actor.username());
        return view(id);
    }

    @Override
    public void delete(UserSession actor, long tourId) {
        AccessGuard.requireAdmin(actor);
        tours.findById(tourId).orElseThrow(() -> new EntityNotFoundException("Тур", tourId));
        try {
            tours.delete(tourId);
            LOG.info("Удалён тур id=" + tourId + ", автор: " + actor.username());
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Нельзя удалить тур: по нему оформлены путёвки");
            }
            throw e;
        }
    }

    private BigDecimal validateCommon(TourForm form) {
        LocalDate start = Validators.requireDate("Дата начала", form.startDate());
        LocalDate end = Validators.requireDate("Дата окончания", form.endDate());
        Validators.requireDateOrder(start, end);
        Validators.requireRange("Количество мест", form.seatsTotal(), 1, MAX_SEATS);
        return Validators.requirePositiveMoney("Цена", form.price(), MAX_PRICE);
    }

    private TourView view(long id) {
        return tours.findViewById(id).orElseThrow(() -> new EntityNotFoundException("Тур", id));
    }
}
