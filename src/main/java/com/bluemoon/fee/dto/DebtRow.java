package com.bluemoon.fee.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/** Công nợ của một căn hộ: số kỳ nợ, tổng nợ, kỳ nợ cũ nhất. */
public record DebtRow(String code, Long periods, BigDecimal total, String oldestPeriod) {
    /** Cảnh báo nợ quá 3 tháng (UC-09, FR-023). */
    public boolean overdue() {
        if (oldestPeriod == null || oldestPeriod.isBlank()) return false;
        return ChronoUnit.MONTHS.between(YearMonth.parse(oldestPeriod), YearMonth.now()) > 3;
    }
}
