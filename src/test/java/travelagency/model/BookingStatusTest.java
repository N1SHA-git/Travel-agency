package travelagency.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingStatusTest {

    @Test
    @DisplayName("Допустимые переходы статусов путёвки")
    void allowedTransitions() {
        assertTrue(BookingStatus.NEW.canTransitionTo(BookingStatus.PAID));
        assertTrue(BookingStatus.NEW.canTransitionTo(BookingStatus.CANCELLED));
        assertTrue(BookingStatus.PAID.canTransitionTo(BookingStatus.COMPLETED));
        assertTrue(BookingStatus.PAID.canTransitionTo(BookingStatus.CANCELLED));
    }

    @Test
    @DisplayName("Недопустимые переходы статусов путёвки")
    void forbiddenTransitions() {
        assertFalse(BookingStatus.NEW.canTransitionTo(BookingStatus.COMPLETED));
        assertFalse(BookingStatus.PAID.canTransitionTo(BookingStatus.NEW));
        assertFalse(BookingStatus.CANCELLED.canTransitionTo(BookingStatus.PAID));
        assertFalse(BookingStatus.COMPLETED.canTransitionTo(BookingStatus.CANCELLED));
    }
}
