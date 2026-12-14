package travelagency.dto;

/** Итог одного запуска фоновой задачи обслуживания. */
public record MaintenanceResult(int cancelledBookings, int completedBookings, int completedTours) {

    public boolean hasChanges() {
        return cancelledBookings > 0 || completedBookings > 0 || completedTours > 0;
    }
}
