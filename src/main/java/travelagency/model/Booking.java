package travelagency.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Оформленная путёвка (запись журнала). */
public record Booking(long id, long tourId, long clientId, long managerId, int personsCount,
                      BigDecimal discountPercent, BigDecimal totalPrice, BookingStatus status,
                      LocalDateTime createdAt, LocalDateTime paidAt) {
}
