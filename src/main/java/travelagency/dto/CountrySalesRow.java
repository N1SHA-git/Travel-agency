package travelagency.dto;

import java.math.BigDecimal;

/** Строка отчёта «Продажи по странам». */
public record CountrySalesRow(String country, long bookingsCount, long personsCount, BigDecimal revenue) {
}
