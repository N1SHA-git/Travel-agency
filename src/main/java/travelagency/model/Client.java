package travelagency.model;

import java.time.LocalDateTime;

/** Клиент туристического агентства. */
public record Client(long id, String fullName, String passportNumber, String phone,
                     String email, LocalDateTime createdAt) {
}
