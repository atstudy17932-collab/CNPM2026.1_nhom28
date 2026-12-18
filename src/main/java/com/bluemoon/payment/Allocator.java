package com.bluemoon.payment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** NGƯỜI 4. Phân bổ tiền vào khoản nợ cũ nhất trước (BR-08). Hàm thuần nên dễ viết unit test. */
public final class Allocator {
    public record Debt(Long assessmentId, BigDecimal remaining) {}
    public record Line(Long assessmentId, BigDecimal amount) {}

    private Allocator() {}

    /** @param debtsOldestFirst khoản nợ đã sắp xếp từ kỳ cũ đến mới. Tiền dư vượt tổng nợ không được phân bổ. */
    public static List<Line> allocate(List<Debt> debtsOldestFirst, BigDecimal amount) {
        List<Line> lines = new ArrayList<>();
        BigDecimal left = amount;
        for (Debt d : debtsOldestFirst) {
            if (left.signum() <= 0) break;
            BigDecimal part = left.min(d.remaining());
            if (part.signum() > 0) {
                lines.add(new Line(d.assessmentId(), part));
                left = left.subtract(part);
            }
        }
        return lines;
    }
}