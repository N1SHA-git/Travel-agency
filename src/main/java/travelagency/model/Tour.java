package travelagency.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Тур: проживание в отеле на определённые даты. Цена указана за одного человека. */
public record Tour(long id, long hotelId, LocalDate startDate, LocalDate endDate,
                   BigDecimal price, int seatsTotal, int seatsAvailable, TourStatus status) {
}
