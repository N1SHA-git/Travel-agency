package travelagency.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dto.PriceQuote;
import travelagency.service.impl.DefaultPricingService;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DefaultPricingServiceTest {

    private final PricingService pricing = new DefaultPricingService();
    private final LocalDate today = LocalDate.of(2026, 12, 3);

    @Test
    @DisplayName("Без скидок: 2 человека, до начала меньше 60 дней")
    void noDiscount() {
        PriceQuote q = pricing.quote(new BigDecimal("1000.00"), 2, today.plusDays(30), today);
        assertEquals(new BigDecimal("2000.00"), q.totalPrice());
        assertEquals(0, q.discountPercent().compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Групповая скидка 5% при 4 и более туристах")
    void groupDiscount() {
        PriceQuote q = pricing.quote(new BigDecimal("1000.00"), 4, today.plusDays(30), today);
        assertEquals(new BigDecimal("3800.00"), q.totalPrice());
        assertEquals(new BigDecimal("4000.00"), q.basePrice());
    }

    @Test
    @DisplayName("Скидка раннего бронирования 3% за 60 дней")
    void earlyBookingDiscount() {
        PriceQuote q = pricing.quote(new BigDecimal("1000.00"), 2, today.plusDays(60), today);
        assertEquals(new BigDecimal("1940.00"), q.totalPrice());
    }

    @Test
    @DisplayName("Скидки суммируются и результат округляется до копеек")
    void discountsAreSummedAndRounded() {
        PriceQuote q = pricing.quote(new BigDecimal("333.33"), 4, today.plusDays(90), today);
        // 1333.32 * 0.92 = 1226.6544 -> 1226.65
        assertEquals(new BigDecimal("1226.65"), q.totalPrice());
        assertEquals(0, q.discountPercent().compareTo(new BigDecimal("8")));
    }
}
