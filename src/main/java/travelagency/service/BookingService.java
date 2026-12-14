package travelagency.service;

import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.NewBookingRequest;
import travelagency.dto.Page;
import travelagency.dto.PriceQuote;
import travelagency.security.UserSession;

/** Журнал оформленных путёвок и жизненный цикл путёвки. */
public interface BookingService {

    Page<BookingView> search(UserSession actor, BookingSearchCriteria criteria);

    /** Предварительный расчёт стоимости для формы оформления. */
    PriceQuote quote(UserSession actor, long tourId, int personsCount);

    /** Оформляет путёвку и договор, занимает места в туре (одна транзакция). */
    BookingView create(UserSession actor, NewBookingRequest request);

    /** Фиксирует оплату: путёвка -> PAID, договор -> SIGNED (одна транзакция). */
    BookingView pay(UserSession actor, long bookingId);

    /** Отменяет путёвку, расторгает договор и возвращает места в тур (одна транзакция). */
    BookingView cancel(UserSession actor, long bookingId);
}
