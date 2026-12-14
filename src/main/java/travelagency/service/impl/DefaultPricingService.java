package travelagency.service.impl;

import travelagency.dto.PriceQuote;
import travelagency.service.PricingService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Тарификация. Все расчёты - в BigDecimal.
 * <ul>
 *   <li>групповая скидка 5% при 4 и более туристах;</li>
 *   <li>скидка раннего бронирования 3%, если до начала тура 60 и более дней;</li>
 *   <li>скидки суммируются.</li>
 * </ul>
 */
public final class DefaultPricingService implements PricingService {

    static final int GROUP_MIN_PERSONS = 4;
    static final BigDecimal GROUP_DISCOUNT = new BigDecimal("5.00");
    static final long EARLY_BOOKING_DAYS = 60;
    static final BigDecimal EARLY_DISCOUNT = new BigDecimal("3.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    @Override
    public PriceQuote quote(BigDecimal pricePerPerson, int personsCount, LocalDate tourStart, LocalDate today) {
        BigDecimal base = pricePerPerson.multiply(BigDecimal.valueOf(personsCount));
        BigDecimal discount = BigDecimal.ZERO.setScale(2);
        if (personsCount >= GROUP_MIN_PERSONS) {
            discount = discount.add(GROUP_DISCOUNT);
        }
        if (ChronoUnit.DAYS.between(today, tourStart) >= EARLY_BOOKING_DAYS) {
            discount = discount.add(EARLY_DISCOUNT);
        }
        BigDecimal total = base.multiply(HUNDRED.subtract(discount))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return new PriceQuote(base.setScale(2, RoundingMode.HALF_UP), discount, total);
    }
}
