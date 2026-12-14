package travelagency.dto;

import travelagency.model.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Договор с данными клиента и тура для отображения и экспорта. */
public record ContractView(long id, long bookingId, String number, String clientName,
                           String passportNumber, String country, String hotel,
                           LocalDate startDate, LocalDate endDate, int personsCount,
                           BigDecimal amount, ContractStatus status, LocalDate signedDate,
                           LocalDateTime createdAt) {
}
