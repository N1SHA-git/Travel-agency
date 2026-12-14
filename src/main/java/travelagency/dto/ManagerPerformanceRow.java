package travelagency.dto;

import java.math.BigDecimal;

/** Строка отчёта «Эффективность менеджеров». */
public record ManagerPerformanceRow(String manager, long bookingsCount, BigDecimal revenue, BigDecimal averageCheck) {
}
