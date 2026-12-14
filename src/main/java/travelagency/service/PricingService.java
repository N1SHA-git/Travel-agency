package travelagency.service;

import travelagency.dto.PriceQuote;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Расчёт стоимости путёвки с учётом скидок. */
public interface PricingService {

    PriceQuote quote(BigDecimal pricePerPerson, int personsCount, LocalDate tourStart, LocalDate today);
}
