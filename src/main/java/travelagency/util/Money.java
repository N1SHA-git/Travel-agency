package travelagency.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Форматирование денежных сумм для текстовых отчётов и CSV (десятичная запятая, 2 знака). */
public final class Money {

    private Money() {
    }

    public static String plain(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
