package travelagency.exception;

/** Запрошенная сущность не найдена в базе данных. */
public class EntityNotFoundException extends TravelAgencyException {

    public EntityNotFoundException(String entityName, Object id) {
        super(entityName + " не найден(а): " + id);
    }
}
