package travelagency.exception;

/** Ошибка валидации входных данных (пустое поле, неверный формат, отрицательное число и т.п.). */
public class ValidationException extends TravelAgencyException {

    public ValidationException(String message) {
        super(message);
    }
}
