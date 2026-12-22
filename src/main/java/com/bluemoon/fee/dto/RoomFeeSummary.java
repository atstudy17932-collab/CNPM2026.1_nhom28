package com.bluemoon.fee.dto;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.fee.FeeAssessment;

import java.math.BigDecimal;
import java.util.List;

/**
 * Kết quả tra cứu & tính phí theo số phòng (US-003, US-004 / FR-014, FR-015):
 * tách bạch Nợ cũ + Phí kỳ này = Tổng thanh toán.
 */
public record RoomFeeSummary(
        Apartment apartment,
        String period,
        List<FeeAssessment> previousDebts,
        List<FeeAssessment> currentItems,
        BigDecimal previousDebt,
        BigDecimal currentPeriodFee,
        BigDecimal totalDue,
        boolean overdue
) {
}
