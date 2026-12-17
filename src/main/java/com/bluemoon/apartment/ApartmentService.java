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
        Apartment a = apartments.save(new Apartment(code, f.getFloorNo(), f.getArea()));
        owners.save(new ApartmentOwner(a, f.getOwnerName().trim(), f.getPhone(), LocalDate.now()));
        audit.log("APARTMENT_CREATE", code);
    }

    /** Đổi chủ hộ: chủ cũ được đóng (toDate), không bị xóa nên vẫn giữ lịch sử. */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void changeOwner(Long apartmentId, String newOwner, String phone) {
        if (newOwner == null || newOwner.isBlank()) throw new BusinessException("Nhập tên chủ hộ mới.");
        Apartment a = get(apartmentId);
        owners.findByApartmentIdAndToDateIsNull(apartmentId).forEach(o -> o.setToDate(LocalDate.now()));
        owners.save(new ApartmentOwner(a, newOwner.trim(), phone, LocalDate.now()));
        audit.log("OWNER_CHANGE", a.getCode() + " -> " + newOwner.trim());
    }

    @Transactional(readOnly = true)
    public List<ApartmentOwner> ownerHistory(Long apartmentId) {
        return owners.findByApartmentIdOrderByFromDateDescIdDesc(apartmentId);
    }
}
