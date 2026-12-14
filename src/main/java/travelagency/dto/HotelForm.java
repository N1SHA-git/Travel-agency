package travelagency.dto;

/** Данные формы отеля. */
public record HotelForm(long countryId, String name, String city, int stars) {
}
