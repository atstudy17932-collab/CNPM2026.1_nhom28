package com.bluemoon.fee;

import com.bluemoon.common.BusinessException;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ngoại lệ cảnh báo đơn giá ngoài khoảng tham chiếu (US-012 AC-3 / BR-04).
 * Cho phép giao diện hiển thị cảnh báo và yêu cầu Trưởng BQT xác nhận lại trước khi lưu.
 */
@Getter
public class RateOutOfRangeException extends BusinessException {
    private final Long feeTypeId;
    private final BigDecimal unitPrice;
    private final LocalDate effectiveFrom;

    public RateOutOfRangeException(Long feeTypeId, BigDecimal unitPrice, LocalDate effectiveFrom, String message) {
        super(message);
        this.feeTypeId = feeTypeId;
        this.unitPrice = unitPrice;
        this.effectiveFrom = effectiveFrom;
    }
}
