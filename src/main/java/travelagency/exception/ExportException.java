package travelagency.exception;

/** Ошибка записи файла экспорта. */
public class ExportException extends TravelAgencyException {

    public ExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
