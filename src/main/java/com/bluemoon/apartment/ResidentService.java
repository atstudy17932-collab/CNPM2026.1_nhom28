package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ResidentForm;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** NGƯỜI 2. Nhân khẩu, tạm trú, tạm vắng (UC-05, UC-06). */
@Service
@RequiredArgsConstructor
public class ResidentService {
    private final ResidentRepository residents;
    private final ResidenceHistoryRepository histories;
    private final ApartmentService apartments;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<Resident> search(String keyword) {
        return residents.search(keyword == null ? "" : keyword.trim());
    }

    @Transactional(readOnly = true)
    public Resident get(Long id) {
        return residents.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy nhân khẩu."));
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ResidentForm f) {
        String idn = f.getIdNumber() == null || f.getIdNumber().isBlank() ? null : f.getIdNumber().trim();
        if (idn != null && residents.existsByIdNumber(idn)) throw new BusinessException("Số CCCD đã tồn tại.");
        Resident r = new Resident();
        r.setApartment(apartments.get(f.getApartmentId()));
        r.setFullName(f.getFullName().trim());
        r.setIdNumber(idn);
        r.setRelation(f.getRelation());
        r.setStatus(f.getStatus());
        residents.save(r);
        addHistory(r, f.getStatus(), f.getFromDate(), null, "");
        audit.log("RESIDENT_CREATE", r.getFullName());
    }

    /** Đổi trạng thái cư trú (tạm trú, tạm vắng...). Lịch sử cũ được giữ lại. */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void changeStatus(Long id, ResidenceStatus status, LocalDate from, LocalDate to, String note) {
        if (from == null) throw new BusinessException("Nhập ngày bắt đầu.");
        if (to != null && to.isBefore(from)) throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu.");
        Resident r = get(id);
        histories.findByResidentIdAndToDateIsNull(id).forEach(h -> h.setToDate(from));
        r.setStatus(status);
        addHistory(r, status, from, to, note);
        audit.log("RESIDENCE_CHANGE", r.getFullName() + " -> " + status);
    }

    @Transactional(readOnly = true)
    public List<ResidenceHistory> history(Long id) {
        return histories.findByResidentIdOrderByFromDateDescIdDesc(id);
    }

    private void addHistory(Resident r, ResidenceStatus s, LocalDate from, LocalDate to, String note) {
        ResidenceHistory h = new ResidenceHistory();
        h.setResident(r);
        h.setStatus(s);
        h.setFromDate(from);
        h.setToDate(to);
        h.setNote(note);
        histories.save(h);
    }
}
