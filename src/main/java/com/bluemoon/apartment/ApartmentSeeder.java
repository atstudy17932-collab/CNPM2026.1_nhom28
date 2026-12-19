package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu mẫu: 12 căn hộ, chủ hộ và tự động đồng bộ 2 chiều (tên, SĐT, CCCD) giữa chủ hộ và nhân khẩu. */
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
                    String phone = "09123456" + (10 + i);
                    String idn = String.format("001090000%03d", i + 1);
                    Apartment apt = new Apartment(floor + "0" + n, floor, new BigDecimal(areas[n - 1] + (floor % 2) * 5));
                    apt.setResidentCount(1);
                    Apartment a = apartments.save(apt);
                    owners.save(new ApartmentOwner(a, names[i], phone, idn, initialDate));
                    saveResidentWithHistory(a, names[i], phone, idn, initialDate);
                    i++;
                }
            }
            return;
        }

        // Đồng bộ 2 chiều cho DB sẵn có:
        // 1) Đổi chủ cũ còn ghi "Chủ hộ" -> "Chủ hộ cũ"
        // 2) Đồng bộ SĐT & CCCD qua lại giữa chủ hộ hiện tại và nhân khẩu tương ứng
        for (ApartmentOwner currentOwner : owners.findByToDateIsNull()) {
            Apartment a = currentOwner.getApartment();
            List<Resident> aptResidents = residents.findByApartmentId(a.getId());
            Resident matched = null;
            for (Resident r : aptResidents) {
                boolean sameName = r.getFullName() != null && r.getFullName().equalsIgnoreCase(currentOwner.getOwnerName());
                if (sameName) {
                    matched = r;
                    if (!ResidentService.isCurrentHeadRelation(r.getRelation())) {
                        r.setRelation("Chủ hộ");
                    }
                    // Đồng bộ SĐT 2 chiều
                    if ((r.getPhone() == null || r.getPhone().isBlank()) && currentOwner.getPhone() != null && !currentOwner.getPhone().isBlank()) {
                        r.setPhone(currentOwner.getPhone());
                    } else if ((currentOwner.getPhone() == null || currentOwner.getPhone().isBlank()) && r.getPhone() != null && !r.getPhone().isBlank()) {
                        currentOwner.setPhone(r.getPhone());
                    }
                    // Đồng bộ CCCD 2 chiều
                    if ((r.getIdNumber() == null || r.getIdNumber().isBlank()) && currentOwner.getIdNumber() != null && !currentOwner.getIdNumber().isBlank()) {
                        r.setIdNumber(currentOwner.getIdNumber());
                    } else if ((currentOwner.getIdNumber() == null || currentOwner.getIdNumber().isBlank()) && r.getIdNumber() != null && !r.getIdNumber().isBlank()) {
                        currentOwner.setIdNumber(r.getIdNumber());
                    }
                } else if (ResidentService.isCurrentHeadRelation(r.getRelation())) {
                    r.setRelation("Chủ hộ cũ");
                }
            }
            if (matched == null) {
                saveResidentWithHistory(a, currentOwner.getOwnerName(), currentOwner.getPhone(), currentOwner.getIdNumber(), currentOwner.getFromDate());
            }
            // Khởi tạo số nhân khẩu cho DB cũ nếu cột resident_count chưa có giá trị
            if (a.getResidentCount() == null) {
                long count = residents.findByApartmentId(a.getId()).stream()
                        .filter(r -> r.getRelation() == null || !r.getRelation().trim().equalsIgnoreCase("Chủ hộ cũ"))
                        .count();
                a.setResidentCount((int) count);
            }
        }
        for (Apartment a : apartments.findAll()) {
            if (a.getResidentCount() == null) {
                a.setResidentCount(residents.findByApartmentId(a.getId()).size());
            }
        }
        // Cấp mã cư dân duy nhất (6 ký tự [a-zA-Z0-9]) cho các nhân khẩu cũ chưa có mã
        for (Resident r : residents.findAll()) {
            if (r.getResidentCode() == null || r.getResidentCode().isBlank()) {
                r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
                residents.save(r);
            }
        }
    }

    private void saveResidentWithHistory(Apartment a, String fullName, String phone, String idNumber, LocalDate fromDate) {
        Resident r = new Resident();
        r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
        r.setApartment(a);
        r.setFullName(fullName);
        r.setPhone(phone);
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
