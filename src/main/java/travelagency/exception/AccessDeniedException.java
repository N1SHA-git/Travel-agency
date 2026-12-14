package travelagency.exception;

/** У пользователя недостаточно прав для выполнения операции. */
public class AccessDeniedException extends TravelAgencyException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
