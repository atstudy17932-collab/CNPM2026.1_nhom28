package com.bluemoon.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Quy tắc BR-06: tiền được làm tròn 3 chữ số thập phân. */
public final class Money {
    private Money() {}

    public static BigDecimal round3(BigDecimal x) {
        return x.setScale(3, RoundingMode.HALF_UP);
    }
}
