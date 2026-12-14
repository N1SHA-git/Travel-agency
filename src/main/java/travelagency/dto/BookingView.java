package travelagency.dto;

import travelagency.model.BookingStatus;
import travelagency.model.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Строка журнала путёвок: путёвка, клиент, тур и договор в одном объекте. */
public record BookingView(long id, long tourId, long clientId, String clientName, String country,
                          String hotel, LocalDate startDate, LocalDate endDate, int personsCount,
                          BigDecimal discountPercent, BigDecimal totalPrice, BookingStatus status,
                          String managerName, LocalDateTime createdAt, long contractId,
                          String contractNumber, ContractStatus contractStatus) {
}
