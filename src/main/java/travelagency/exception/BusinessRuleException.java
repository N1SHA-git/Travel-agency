package travelagency.exception;

/** Нарушено бизнес-правило предметной области (нет мест, недопустимый переход статуса и т.д.). */
public class BusinessRuleException extends TravelAgencyException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
