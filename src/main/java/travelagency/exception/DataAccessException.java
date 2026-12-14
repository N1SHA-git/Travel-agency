package travelagency.exception;

/** Ошибка при работе с базой данных (обёртка над SQLException). */
public class DataAccessException extends TravelAgencyException {

    /** Класс SQLSTATE 23 означает нарушение ограничения целостности (FOREIGN KEY, UNIQUE, CHECK). */
    private static final String CONSTRAINT_VIOLATION_CLASS = "23";

    private final String sqlState;

    public DataAccessException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public DataAccessException(String message, Throwable cause) {
        this(message, null, cause);
    }

    public boolean isConstraintViolation() {
        return sqlState != null && sqlState.startsWith(CONSTRAINT_VIOLATION_CLASS);
    }
}
