package travelagency.exception;

/** Базовое исключение приложения. Все собственные исключения наследуются от него. */
public class TravelAgencyException extends RuntimeException {

    public TravelAgencyException(String message) {
        super(message);
    }

    public TravelAgencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
