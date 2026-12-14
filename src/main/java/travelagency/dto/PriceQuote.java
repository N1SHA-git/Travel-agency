package travelagency.dto;

import java.math.BigDecimal;

/** Результат расчёта стоимости путёвки. */
public record PriceQuote(BigDecimal basePrice, BigDecimal discountPercent, BigDecimal totalPrice) {
}
