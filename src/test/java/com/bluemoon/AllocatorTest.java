package com.bluemoon;

import com.bluemoon.common.Money;
import com.bluemoon.payment.Allocator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AllocatorTest {
    @Test
    void paysOldestDebtFirst() {
        var debts = List.of(new Allocator.Debt(1L, new BigDecimal("100")), new Allocator.Debt(2L, new BigDecimal("100")),
                new Allocator.Debt(3L, new BigDecimal("100")));
        var lines = Allocator.allocate(debts, new BigDecimal("150"));
        assertEquals(2, lines.size());
        assertEquals(new BigDecimal("100"), lines.get(0).amount());
        assertEquals(new BigDecimal("50"), lines.get(1).amount());
    }

    @Test
    void excessMoneyIsNotAllocated() {
        var lines = Allocator.allocate(List.of(new Allocator.Debt(1L, new BigDecimal("100"))), new BigDecimal("500"));
        assertEquals(1, lines.size());
        assertEquals(new BigDecimal("100"), lines.get(0).amount());
    }

    @Test
    void feeIsRoundedToThreeDecimals() {
        assertEquals(new BigDecimal("800010.000"), Money.round3(new BigDecimal("80").multiply(new BigDecimal("10000.125"))));
    }
}
