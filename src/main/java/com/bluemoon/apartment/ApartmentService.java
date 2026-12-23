package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ApartmentForm;
import com.bluemoon.apartment.dto.ApartmentRow;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** NGƯỜI 2. Căn hộ và chủ hộ (UC-04). Kế toán chỉ xem; Trưởng BQT thêm/sửa. */
@Service
@RequiredArgsConstructor
public class ApartmentService {
    private final ApartmentRepository apartments;
    private final ApartmentOwnerRepository owners;
    private final ResidentRepository residents;
    private final ResidenceHistoryRepository histories;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<ApartmentRow> search(String keyword) {
        return apartments.search(keyword == null ? "" : keyword.trim()).stream()
                .sorted(Comparator.comparingInt((ApartmentRow r) -> extractNumber(r.code()))
                        .thenComparing(ApartmentRow::code, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public Apartment get(Long id) {
        return apartments.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy căn hộ."));
    }

    @Transactional(readOnly = true)
    public Apartment getByCode(String code) {
        String validCode = InputValidator.validateApartmentCode(code);
        return apartments.findByCodeIgnoreCase(validCode)
                .orElseThrow(() -> new BusinessException("Không tìm thấy căn hộ số " + validCode + "."));
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ApartmentForm f) {
        create(f, null);
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ApartmentForm f, String avatarUrl) {
        String code = InputValidator.validateApartmentCode(f.getCode());
        if (apartments.existsByCode(code)) throw new BusinessException("Số căn hộ đã tồn tại.");
        String ownerName = InputValidator.validateFullName(f.getOwnerName(), "tên chủ hộ");
        String phone = InputValidator.validatePhone(f.getPhone());
        String idn = InputValidator.validateIdNumber(f.getIdNumber());
        if (idn != null && residents.existsByIdNumber(idn)) {
            throw new BusinessException("Số CCCD đã tồn tại trong danh sách nhân khẩu.");
        }
        LocalDate today = LocalDate.now();
        Apartment entity = new Apartment(code, f.getFloorNo(), f.getArea());
        entity.setAvatarUrl(avatarUrl); // Ảnh đại diện căn hộ KHÔNG đồng bộ ngược sang nhân khẩu
        entity.setResidentCount(1); // Khởi tạo 1 nhân khẩu (chủ hộ ban đầu)
        Apartment a = apartments.save(entity);
        owners.save(new ApartmentOwner(a, ownerName, phone, idn, today));
        syncOwnerAsResident(a, ownerName, phone, idn, today, "Chủ hộ ban đầu");
        audit.log("APARTMENT_CREATE", code);
    }

    /** Cập nhật ảnh đại diện căn hộ (chỉ lưu cho căn hộ, KHÔNG đồng bộ sang nhân khẩu). */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void updateAvatar(Long apartmentId, String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) {
            throw new BusinessException("Chọn tệp ảnh đại diện hợp lệ.");
        }
        Apartment a = get(apartmentId);
        a.setAvatarUrl(avatarUrl);
        audit.log("APARTMENT_AVATAR", a.getCode());
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void changeOwner(Long apartmentId, String newOwner, String phone) {
        changeOwner(apartmentId, newOwner, phone, null);
    }

    /**
     * Đổi chủ hộ:
     * - Chủ cũ được đóng (toDate), không bị xóa nên vẫn giữ lịch sử.
     * - Chuyển chủ hộ cũ thành "Chủ hộ cũ" và đánh dấu các nhân khẩu cùng căn hộ thuộc chủ cũ "(chủ cũ)".
     * - Đồng bộ tên, SĐT, CCCD chủ hộ mới sang bảng nhân khẩu & lịch sử cư trú.
     */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void changeOwner(Long apartmentId, String newOwner, String phone, String idNumber) {
        String validNewOwner = InputValidator.validateFullName(newOwner, "tên chủ hộ mới");
        String validPhone = InputValidator.validatePhone(phone);
        String validIdn = InputValidator.validateIdNumber(idNumber);
        Apartment a = get(apartmentId);
        LocalDate today = LocalDate.now();

        owners.findByApartmentIdAndToDateIsNull(apartmentId).forEach(o -> o.setToDate(today));
        owners.save(new ApartmentOwner(a, validNewOwner, validPhone, validIdn, today));

        Resident matchedExisting = null;
        for (Resident r : residents.findByApartmentId(apartmentId)) {
            if (r.getFullName() != null && r.getFullName().equalsIgnoreCase(validNewOwner)) {
                r.setRelation("Chủ hộ");
                r.setPhone(validPhone);
                if (validIdn != null && !residents.existsByIdNumberAndIdNot(validIdn, r.getId())) {
                    r.setIdNumber(validIdn);
                }
                matchedExisting = r;
                continue;
            }
            String rel = r.getRelation() == null ? "" : r.getRelation().trim();
            if (ResidentService.isOldHouseholdRelation(rel)) {
                continue;
            }
            if (rel.equalsIgnoreCase("Chủ hộ")) {
                r.setRelation("Chủ hộ cũ");
            } else if (rel.isEmpty()) {
                r.setRelation("Nhân khẩu (chủ cũ)");
            } else {
                r.setRelation(rel + " (chủ cũ)");
            }
            ResidenceHistory hist = new ResidenceHistory();
            hist.setResident(r);
            hist.setStatus(r.getStatus() != null ? r.getStatus() : ResidenceStatus.PERMANENT);
            hist.setFromDate(today);
            hist.setToDate(today);
            hist.setNote("Đổi chủ hộ căn hộ " + a.getCode() + ": quan hệ đổi thành \"" + r.getRelation() + "\"");
            histories.save(hist);
        }

        if (matchedExisting == null) {
            if (validIdn != null && residents.existsByIdNumber(validIdn)) {
                throw new BusinessException("Số CCCD đã tồn tại trong danh sách nhân khẩu.");
            }
            syncOwnerAsResident(a, validNewOwner, validPhone, validIdn, today, "Chuyển đổi chủ hộ");
        }
        audit.log("OWNER_CHANGE", a.getCode() + " -> " + validNewOwner);
    }

    @Transactional(readOnly = true)
    public List<ApartmentOwner> ownerHistory(Long apartmentId) {
        return owners.findByApartmentIdOrderByFromDateDescIdDesc(apartmentId);
    }

    private void syncOwnerAsResident(Apartment a, String ownerName, String phone, String idNumber, LocalDate fromDate, String note) {
        if (a.getId() != null && residents.existsByApartmentIdAndFullNameIgnoreCase(a.getId(), ownerName)) {
            return;
        }
        Resident r = new Resident();
        r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
        r.setApartment(a);
        r.setFullName(ownerName);
        r.setPhone(phone);
        r.setIdNumber(idNumber);
        r.setRelation("Chủ hộ");
        r.setStatus(ResidenceStatus.PERMANENT);
        residents.save(r);

        ResidenceHistory h = new ResidenceHistory();
        h.setResident(r);
        h.setStatus(ResidenceStatus.PERMANENT);
        h.setFromDate(fromDate);
        h.setNote(note);
        histories.save(h);
    }

    static int extractNumber(String code) {
        if (code == null) return Integer.MAX_VALUE;
        String digits = code.replaceAll("\\D+", "");
        if (digits.isEmpty()) return Integer.MAX_VALUE;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
}
