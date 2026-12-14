package travelagency.dto;

/** Данные формы клиента (до валидации). */
public record ClientForm(String fullName, String passportNumber, String phone, String email) {
}
