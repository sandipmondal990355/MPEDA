package com.mpeda.app.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class QuantityUtils {
    private QuantityUtils() {}

    public static String normalizeUnit(String unit) {
        return (unit == null || unit.isBlank()) ? "KG" : unit.trim().toUpperCase();
    }

    public static BigDecimal qty(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }
}
