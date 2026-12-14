package travelagency.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Договор с клиентом. Каждой путёвке соответствует ровно один договор. */
public record Contract(long id, long bookingId, String number, BigDecimal amount,
                       ContractStatus status, LocalDate signedDate, LocalDateTime createdAt) {
}
