package travelagency.exception;

/** Неверный логин или пароль. */
public class AuthenticationException extends TravelAgencyException {

    public AuthenticationException(String message) {
        super(message);
    }
}
