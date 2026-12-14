package travelagency.dao;

import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.Page;
import travelagency.model.Booking;
import travelagency.model.BookingStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Доступ к таблице bookings (журнал путёвок). */
public interface BookingDao {

    Optional<Booking> findById(long id);

    Optional<Booking> findByIdForUpdate(long id);

    Optional<BookingView> findViewById(long id);

    Page<BookingView> search(BookingSearchCriteria criteria);

    Booking insert(Booking booking);

    void updateStatus(long id, BookingStatus status, LocalDateTime paidAt);

    /** Есть ли у клиента действующая (NEW/PAID) путёвка на этот тур. */
    boolean existsActiveForClientAndTour(long clientId, long tourId);

    /** Идентификаторы неоплаченных путёвок, созданных раньше указанного момента. */
    List<Long> findUnpaidCreatedBefore(LocalDateTime threshold);

    /** Переводит оплаченные путёвки завершившихся туров в COMPLETED. */
    int completePaidForFinishedTours(LocalDate today);
}
