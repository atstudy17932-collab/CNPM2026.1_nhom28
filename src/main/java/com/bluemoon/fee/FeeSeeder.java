package com.bluemoon.fee;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dữ liệu mẫu: 2 loại phí, đơn giá, khoản phải thu kỳ 2026-10 và 2026-11. */
@Component
@Order(3)
@RequiredArgsConstructor
public class FeeSeeder implements CommandLineRunner {
    private final FeeTypeRepository types;
    private final FeeRateRepository rates;
    private final FeeService feeService;

    @Override
    public void run(String... args) {
        if (types.count() > 0) return;
        FeeType service = types.save(new FeeType("SERVICE", "Phí dịch vụ"));
        FeeType mgmt = types.save(new FeeType("MGMT", "Phí quản lý"));
        rates.save(new FeeRate(service, new BigDecimal("5000"), LocalDate.of(2026, 1, 1)));
        rates.save(new FeeRate(mgmt, new BigDecimal("7000"), LocalDate.of(2026, 1, 1)));
        for (String period : new String[]{"2026-10", "2026-11"}) {
            feeService.generate(service.getId(), period);
            feeService.generate(mgmt.getId(), period);
        }
    }
}
