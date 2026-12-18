package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dữ liệu mẫu: 12 căn hộ, chủ hộ và tự động đồng bộ chủ hộ hiện tại / chủ hộ cũ sang danh sách nhân khẩu. */
@Component
@Order(2)
@RequiredArgsConstructor
public class ApartmentSeeder implements CommandLineRunner {
    private final ApartmentRepository apartments;
    private final ApartmentOwnerRepository owners;
    private final ResidentRepository residents;
    private final ResidenceHistoryRepository histories;

    @Override
    @Transactional
    public void run(String... args) {
        if (apartments.count() == 0) {
            String[] names = {"Phạm Văn Hiếu", "Nguyễn Thị Kim Thoa", "Hoàng Thúy Hà", "Vũ Quang Vĩnh", "Trần Bảo An", "Lê Minh Châu",
                    "Đỗ Thanh Hương", "Ngô Đức Long", "Bùi Thị Lan", "Phan Quốc Bảo", "Đặng Mai Anh", "Dương Văn Tú"};
            int[] areas = {55, 68, 80};
            LocalDate initialDate = LocalDate.of(2023, 6, 1);
            int i = 0;
            for (int floor = 5; floor <= 8; floor++) {
                for (int n = 1; n <= 3; n++) {
                    Apartment a = apartments.save(new Apartment(floor + "0" + n, floor, new BigDecimal(areas[n - 1] + (floor % 2) * 5)));
                    owners.save(new ApartmentOwner(a, names[i], "09123456" + (10 + i), initialDate));
                    saveResidentWithHistory(a, names[i], String.format("001090000%03d", i + 1), initialDate);
                    i++;
                }
            }
            return;
        }

        // Đồng bộ DB sẵn có:
        // 1) Chủ hộ nào không còn là chủ hộ hiện tại nhưng vẫn ghi "Chủ hộ" -> đổi thành "Chủ hộ cũ"
        // 2) Chủ hộ hiện tại chưa có trong bảng resident -> bổ sung vào resident + residence_history
        for (ApartmentOwner currentOwner : owners.findByToDateIsNull()) {
            Apartment a = currentOwner.getApartment();
            for (Resident r : residents.findByApartmentIdAndRelation(a.getId(), "Chủ hộ")) {
                if (r.getFullName() == null || !r.getFullName().equalsIgnoreCase(currentOwner.getOwnerName())) {
                    r.setRelation("Chủ hộ cũ");
                }
            }
            if (!residents.existsByApartmentIdAndFullNameIgnoreCase(a.getId(), currentOwner.getOwnerName())) {
                saveResidentWithHistory(a, currentOwner.getOwnerName(), null, currentOwner.getFromDate());
            }
        }
    }

    private void saveResidentWithHistory(Apartment a, String fullName, String idNumber, LocalDate fromDate) {
        Resident r = new Resident();
        r.setApartment(a);
        r.setFullName(fullName);
        r.setIdNumber(idNumber);
        r.setRelation("Chủ hộ");
        r.setStatus(ResidenceStatus.PERMANENT);
        residents.save(r);

        ResidenceHistory h = new ResidenceHistory();
        h.setResident(r);
        h.setStatus(ResidenceStatus.PERMANENT);
        h.setFromDate(fromDate != null ? fromDate : LocalDate.now());
        h.setNote("Đồng bộ từ chủ hộ");
        histories.save(h);
    }
}
