package travelagency.dto;

/** Данные для оформления новой путёвки. */
public record NewBookingRequest(long tourId, long clientId, int personsCount) {
}
