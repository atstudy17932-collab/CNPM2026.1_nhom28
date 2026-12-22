package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Bản seeder căn hộ tối giản để chạy độc lập nhánh fee (tạo 12 căn hộ mẫu nếu DB trống).
 * Khi gộp nhánh Người 2 sẽ dùng bản đầy đủ của Người 2.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class ApartmentSeeder implements CommandLineRunner {
    private final ApartmentRepository apartments;

    @Override
    public void run(String... args) {
        if (apartments.count() > 0) return;
        int[] areas = {55, 68, 80};
        for (int floor = 5; floor <= 8; floor++) {
            for (int n = 1; n <= 3; n++) {
                apartments.save(new Apartment(floor + "0" + n, floor, new BigDecimal(areas[n - 1] + (floor % 2) * 5)));
            }
        }
    }
}
