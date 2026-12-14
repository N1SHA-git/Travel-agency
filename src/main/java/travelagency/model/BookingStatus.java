package travelagency.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Жизненный цикл путёвки (статусная модель).
 *
 * <pre>
 * NEW ──► PAID ──► COMPLETED
 *  │       │
 *  └──► CANCELLED ◄──┘
 * </pre>
 */
public enum BookingStatus {
    NEW("Оформлена"),
    PAID("Оплачена"),
    CANCELLED("Отменена"),
    COMPLETED("Завершена");

    private final String title;

    BookingStatus(String title) {
        this.title = title;
    }

    /** Допустимые следующие статусы из текущего. */
    public Set<BookingStatus> allowedNext() {
        return switch (this) {
            case NEW -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(COMPLETED, CANCELLED);
            case CANCELLED, COMPLETED -> EnumSet.noneOf(BookingStatus.class);
        };
    }

    public boolean canTransitionTo(BookingStatus next) {
        return allowedNext().contains(next);
    }

    @Override
    public String toString() {
        return title;
    }
}
