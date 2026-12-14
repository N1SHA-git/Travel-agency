package travelagency.dto;

import java.math.BigDecimal;

/** Строка отчёта «Выручка по месяцам». */
public record MonthlyRevenueRow(int year, int month, long bookingsCount, BigDecimal revenue) {
}
