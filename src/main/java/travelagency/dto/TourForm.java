package travelagency.dto;

import travelagency.model.TourStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Данные формы тура. Для нового тура id = null. */
public record TourForm(Long id, long hotelId, LocalDate startDate, LocalDate endDate,
                       BigDecimal price, int seatsTotal, TourStatus status) {
}
