package travelagency.dto;

import travelagency.model.TourStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Представление тура для интерфейса: тур вместе с названием отеля и страны. */
public record TourView(long id, long hotelId, String country, String hotel, String city, int stars,
                       LocalDate startDate, LocalDate endDate, BigDecimal price,
                       int seatsTotal, int seatsAvailable, TourStatus status) {

    /** Краткое описание тура для списков и договоров. */
    public String title() {
        return country + ", " + hotel + " (" + startDate + " - " + endDate + ")";
    }
}
