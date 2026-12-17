package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dữ liệu mẫu: 12 căn hộ, chủ hộ và vài nhân khẩu. */
@Component
@Order(2)
@RequiredArgsConstructor
public class ApartmentSeeder implements CommandLineRunner {
    private final ApartmentRepository apartments;
    private final ApartmentOwnerRepository owners;
    private final ResidentRepository residents;

    @Override
    public void run(String... args) {
        if (apartments.count() > 0) return;
        String[] names = {"Phạm Văn Hiếu", "Nguyễn Thị Kim Thoa", "Hoàng Thúy Hà", "Vũ Quang Vĩnh", "Trần Bảo An", "Lê Minh Châu",
                "Đỗ Thanh Hương", "Ngô Đức Long", "Bùi Thị Lan", "Phan Quốc Bảo", "Đặng Mai Anh", "Dương Văn Tú"};
        int[] areas = {55, 68, 80};
        int i = 0;
        for (int floor = 5; floor <= 8; floor++) {
            for (int n = 1; n <= 3; n++) {
                Apartment a = apartments.save(new Apartment(floor + "0" + n, floor, new BigDecimal(areas[n - 1] + (floor % 2) * 5)));
                owners.save(new ApartmentOwner(a, names[i], "09123456" + (10 + i), LocalDate.of(2023, 6, 1)));
                if (i < 2) {
                    Resident r = new Resident();
                    r.setApartment(a);
                    r.setFullName(names[i]);
                    r.setIdNumber("00109000000" + (i + 1));
                    r.setRelation("Chủ hộ");
                    residents.save(r);
                }
                i++;
            }
        }
    }
}
