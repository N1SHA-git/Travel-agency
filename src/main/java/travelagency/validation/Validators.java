package travelagency.validation;

import travelagency.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** Набор статических проверок входных данных. Все ошибки - ValidationException с понятным текстом. */
public final class Validators {

    private Validators() {
    }

    public static String requireNotBlank(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Поле «" + field + "» не должно быть пустым");
        }
        return value.trim();
    }

    public static String requireLength(String field, String value, int min, int max) {
        String trimmed = requireNotBlank(field, value);
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new ValidationException("Поле «" + field + "»: длина должна быть от " + min + " до " + max + " символов");
        }
        return trimmed;
    }

    public static String requireMatches(String field, String value, Pattern pattern, String hint) {
        String trimmed = requireNotBlank(field, value);
        if (!pattern.matcher(trimmed).matches()) {
            throw new ValidationException("Поле «" + field + "»: неверный формат. " + hint);
        }
        return trimmed;
    }

    public static int requireRange(String field, int value, int min, int max) {
        if (value < min || value > max) {
            throw new ValidationException("Поле «" + field + "» должно быть от " + min + " до " + max);
        }
        return value;
    }

    public static BigDecimal requirePositiveMoney(String field, BigDecimal value, BigDecimal max) {
        if (value == null) {
            throw new ValidationException("Поле «" + field + "» не заполнено");
        }
        if (value.signum() <= 0) {
            throw new ValidationException("Поле «" + field + "» должно быть положительным");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Поле «" + field + "»: не более двух знаков после запятой");
        }
        if (value.compareTo(max) > 0) {
            throw new ValidationException("Поле «" + field + "» не должно превышать " + max.toPlainString());
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static LocalDate requireDate(String field, LocalDate value) {
        if (value == null) {
            throw new ValidationException("Поле «" + field + "» не заполнено");
        }
        return value;
    }

    public static void requireDateOrder(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new ValidationException("Дата окончания не может быть раньше даты начала");
        }
    }
}
