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
        return apartments.search(keyword == null ? "" : keyword.trim());
    }

    @Transactional(readOnly = true)
    public Apartment get(Long id) {
        return apartments.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy căn hộ."));
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ApartmentForm f) {
        String code = f.getCode().trim();
        if (apartments.existsByCode(code)) throw new BusinessException("Số căn hộ đã tồn tại.");
        String ownerName = f.getOwnerName().trim();
        LocalDate today = LocalDate.now();
        Apartment a = apartments.save(new Apartment(code, f.getFloorNo(), f.getArea()));
        owners.save(new ApartmentOwner(a, ownerName, f.getPhone(), today));
        syncOwnerAsResident(a, ownerName, today, "Chủ hộ ban đầu");
        audit.log("APARTMENT_CREATE", code);
    }

    /** Đổi chủ hộ: chủ cũ được đóng (toDate), không bị xóa nên vẫn giữ lịch sử; đồng bộ sang bảng nhân khẩu. */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void changeOwner(Long apartmentId, String newOwner, String phone) {
        if (newOwner == null || newOwner.isBlank()) throw new BusinessException("Nhập tên chủ hộ mới.");
        Apartment a = get(apartmentId);
        String trimmedNewOwner = newOwner.trim();
        LocalDate today = LocalDate.now();
        owners.findByApartmentIdAndToDateIsNull(apartmentId).forEach(o -> o.setToDate(today));
        owners.save(new ApartmentOwner(a, trimmedNewOwner, phone, today));
        // Cập nhật quan hệ của chủ hộ cũ trong danh sách nhân khẩu (giữ nguyên hồ sơ lịch sử)
        residents.findByApartmentIdAndRelation(apartmentId, "Chủ hộ")
                .forEach(r -> r.setRelation("Chủ hộ cũ"));
        syncOwnerAsResident(a, trimmedNewOwner, today, "Chuyển đổi chủ hộ");
        audit.log("OWNER_CHANGE", a.getCode() + " -> " + trimmedNewOwner);
    }

    @Transactional(readOnly = true)
    public List<ApartmentOwner> ownerHistory(Long apartmentId) {
        return owners.findByApartmentIdOrderByFromDateDescIdDesc(apartmentId);
    }

    private void syncOwnerAsResident(Apartment a, String ownerName, LocalDate fromDate, String note) {
        if (a.getId() != null && residents.existsByApartmentIdAndFullNameIgnoreCase(a.getId(), ownerName)) {
            return;
        }
        Resident r = new Resident();
        r.setApartment(a);
        r.setFullName(ownerName);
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
}
