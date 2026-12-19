package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ResidentForm;
import com.bluemoon.apartment.dto.ResidentUpdateForm;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** NGƯỜI 2. Nhân khẩu, tạm trú, tạm vắng (UC-05, UC-06). */
@Service
@RequiredArgsConstructor
public class ResidentService {
    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");

    private final ResidentRepository residents;
    private final ResidenceHistoryRepository histories;
    private final ApartmentOwnerRepository owners;
    private final ApartmentService apartments;
    private final AuditService audit;

    /**
     * Tìm kiếm & sắp xếp nhân khẩu theo đúng quy tắc:
     * 1. Nhóm hộ hiện tại lên trước; Chủ hộ cũ và nhân khẩu thuộc chủ cũ xuống cuối danh sách.
     * 2. Gom nhóm theo căn hộ và tăng dần theo số căn hộ.
     * 3. Quan hệ giảm dần theo thứ bậc (Chủ hộ > Vợ/Chồng > Cụ/Kị > Ông/Bà > Bố/Mẹ > Anh/Chị/Em > Con > Cháu > Khác).
     * 4. Họ tên giảm dần theo thứ tự từ điển tiếng Việt (Z -> A).
     */
    @Transactional(readOnly = true)
    public List<Resident> search(String keyword) {
        Collator viCollator = Collator.getInstance(VI_LOCALE);
        viCollator.setStrength(Collator.PRIMARY);

        Comparator<Resident> comparator = Comparator
                .comparingInt((Resident r) -> isOldHouseholdRelation(r.getRelation()) ? 1 : 0)
                .thenComparingInt(r -> ApartmentService.extractNumber(r.getApartment() == null ? null : r.getApartment().getCode()))
                .thenComparing(r -> r.getApartment() == null ? "" : r.getApartment().getCode(), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(r -> relationPriority(r.getRelation()))
                .thenComparing(r -> r.getFullName() == null ? "" : r.getFullName(), viCollator.reversed());

        return residents.search(keyword == null ? "" : keyword.trim()).stream()
                .sorted(comparator)
                .toList();
    }

    @Transactional(readOnly = true)
    public Resident get(Long id) {
        return residents.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy nhân khẩu."));
    }

    /** Tra cứu cư dân theo mã cư dân (chính xác) hoặc họ tên (không phân biệt hoa thường). */
    @Transactional(readOnly = true)
    public Optional<Resident> lookup(String key) {
        if (key == null || key.isBlank()) return Optional.empty();
        String trimmed = key.trim();
        Optional<Resident> byCode = residents.findByResidentCode(trimmed);
        if (byCode.isPresent()) return byCode;
        return residents.findFirstByFullNameIgnoreCase(trimmed);
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ResidentForm f) {
        create(f, null);
    }

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(ResidentForm f, String avatarUrl) {
        String fullName = InputValidator.validateFullName(f.getFullName(), "họ tên nhân khẩu");
        String idn = InputValidator.validateIdNumber(f.getIdNumber());
        String phone = InputValidator.validatePhone(f.getPhone());
        String relation = InputValidator.validateRelation(f.getRelation());
        if (idn != null && residents.existsByIdNumber(idn)) throw new BusinessException("Số CCCD đã tồn tại.");
        Apartment apt = apartments.get(f.getApartmentId());
        if (isCurrentHeadRelation(relation) && apt.getId() != null
                && !owners.findByApartmentIdAndToDateIsNull(apt.getId()).isEmpty()) {
            throw new BusinessException("Căn hộ " + apt.getCode() + " đã có chủ hộ hiện tại. Vui lòng dùng chức năng Đổi chủ hộ ở trang Căn hộ.");
        }
        Resident r = new Resident();
        r.setResidentCode(ResidentCodeGenerator.generateUnique(residents));
        r.setApartment(apt);
        r.setFullName(fullName);
        r.setIdNumber(idn);
        r.setPhone(phone);
        r.setRelation(relation);
        r.setStatus(f.getStatus());
        r.setAvatarUrl(avatarUrl);
        residents.save(r);
        apt.incrementResidentCount();
        String initNote = "Thêm mới nhân khẩu tại căn hộ " + apt.getCode()
                + (relation != null && !relation.isBlank() ? " (" + relation + ")" : "");
        addHistory(r, f.getStatus(), f.getFromDate(), null, initNote);
        if (isCurrentHeadRelation(relation)) {
            owners.save(new ApartmentOwner(apt, fullName, phone, idn, f.getFromDate() != null ? f.getFromDate() : LocalDate.now()));
            if (avatarUrl != null && !avatarUrl.isBlank()) {
                apt.setAvatarUrl(avatarUrl);
            }
        }
        audit.log("RESIDENT_CREATE", r.getFullName());
    }

    /**
     * Cập nhật thông tin nhân khẩu & ghi chi tiết lịch sử thay đổi.
     * - Chỉ đồng bộ tên/SĐT/CCCD/ảnh sang chủ hộ căn hộ khi nhân khẩu VẪN LÀ "Chủ hộ" của CÙNG căn hộ.
     * - Nếu đổi quan hệ thành "Chủ hộ" ở căn hộ đã có chủ hộ hiện tại -> từ chối để tránh ghi đè chủ hộ.
     * - Nếu chủ hộ cũ rời căn hộ hoặc đổi sang quan hệ khác -> đóng bản ghi chủ hộ ở căn hộ cũ, không đụng tới chủ hộ căn hộ mới.
     */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void update(Long id, ResidentUpdateForm f, String avatarUrl) {
        Resident r = get(id);
        Apartment oldApt = r.getApartment();
        String oldName = r.getFullName();
        String oldPhone = r.getPhone();
        String oldIdn = r.getIdNumber();
        String oldRelation = r.getRelation();

        String fullName = InputValidator.validateFullName(f.getFullName(), "họ tên nhân khẩu");
        String phone = InputValidator.validatePhone(f.getPhone());
        String idn = InputValidator.validateIdNumber(f.getIdNumber());
        String relation = InputValidator.validateRelation(f.getRelation());
        if (idn != null && residents.existsByIdNumberAndIdNot(idn, id)) {
            throw new BusinessException("Số CCCD đã tồn tại ở nhân khẩu khác.");
        }

        Apartment apt;
        if (f.getApartmentCode() != null && !f.getApartmentCode().isBlank()) {
            apt = apartments.getByCode(f.getApartmentCode());
        } else if (f.getApartmentId() != null) {
            apt = apartments.get(f.getApartmentId());
        } else {
            throw new BusinessException("Vui lòng nhập số căn hộ.");
        }

        boolean wasHead = isCurrentHeadRelation(oldRelation);
        boolean nowHead = isCurrentHeadRelation(relation);
        boolean movedApt = oldApt != null && apt != null && !Objects.equals(oldApt.getId(), apt.getId());

        if (nowHead && (!wasHead || movedApt)) {
            if (apt.getId() != null && !owners.findByApartmentIdAndToDateIsNull(apt.getId()).isEmpty()) {
                throw new BusinessException("Căn hộ " + apt.getCode() + " đã có chủ hộ hiện tại. Vui lòng dùng chức năng Đổi chủ hộ ở trang Căn hộ.");
            }
        }

        if (movedApt) {
            oldApt.decrementResidentCount();
            apt.incrementResidentCount();
        }

        r.setApartment(apt);
        r.setFullName(fullName);
        r.setPhone(phone);
        r.setIdNumber(idn);
        r.setRelation(relation);
        boolean avatarChanged = avatarUrl != null && !avatarUrl.isBlank();
        if (avatarChanged) {
            r.setAvatarUrl(avatarUrl);
        }
        residents.save(r);

        LocalDate today = LocalDate.now();
        if (wasHead && (!nowHead || movedApt) && oldApt != null && oldApt.getId() != null) {
            owners.findByApartmentIdAndToDateIsNull(oldApt.getId()).forEach(o -> {
                if (o.getOwnerName() != null && o.getOwnerName().equalsIgnoreCase(oldName)) {
                    o.setToDate(today);
                }
            });
        }
        if (wasHead && nowHead && !movedApt) {
            syncResidentToApartment(apt, fullName, phone, idn, avatarUrl);
        } else if (nowHead && (!wasHead || movedApt)) {
            owners.save(new ApartmentOwner(apt, fullName, phone, idn, today));
            if (avatarChanged) {
                apt.setAvatarUrl(avatarUrl);
            }
        }

        List<String> changes = new ArrayList<>();
        if (!Objects.equals(oldName, fullName)) {
            changes.add("Đổi họ tên: \"" + safeStr(oldName) + "\" → \"" + fullName + "\"");
        }
        if (movedApt) {
            changes.add("Chuyển căn hộ: " + oldApt.getCode() + " → " + apt.getCode());
        }
        if (!Objects.equals(normalizeEmpty(oldRelation), normalizeEmpty(relation))) {
            changes.add("Đổi quan hệ: \"" + safeStr(oldRelation) + "\" → \"" + safeStr(relation) + "\"");
        }
        if (!Objects.equals(normalizeEmpty(oldPhone), normalizeEmpty(phone))) {
            changes.add("Đổi SĐT: \"" + safeStr(oldPhone) + "\" → \"" + safeStr(phone) + "\"");
        }
        if (!Objects.equals(normalizeEmpty(oldIdn), normalizeEmpty(idn))) {
            changes.add("Đổi CCCD: \"" + safeStr(oldIdn) + "\" → \"" + safeStr(idn) + "\"");
        }
        if (avatarChanged) {
            changes.add("Cập nhật ảnh đại diện");
        }
        if (!changes.isEmpty()) {
            String note = "Cập nhật thông tin: " + String.join("; ", changes);
            if (note.length() > 500) note = note.substring(0, 497) + "...";
            addHistory(r, r.getStatus() != null ? r.getStatus() : ResidenceStatus.PERMANENT, today, today, note);
        }

        audit.log("RESIDENT_UPDATE", r.getFullName());
    }

    /** Xóa nhân khẩu khỏi căn hộ và tự động giảm số nhân khẩu của căn hộ tương ứng. */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void delete(Long id) {
        Resident r = get(id);
        Apartment apt = r.getApartment();
        String name = r.getFullName();
        histories.deleteByResidentId(id);
        residents.delete(r);
        if (apt != null) {
            apt.decrementResidentCount();
        }
        audit.log("RESIDENT_DELETE", name);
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

    private void syncResidentToApartment(Apartment apt, String fullName, String phone, String idn, String avatarUrl) {
        if (apt == null) return;
        if (apt.getId() != null) {
            owners.findByApartmentIdAndToDateIsNull(apt.getId()).forEach(o -> {
                o.setOwnerName(fullName);
                o.setPhone(phone);
                o.setIdNumber(idn);
            });
        }
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            apt.setAvatarUrl(avatarUrl);
        }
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

    public static boolean isCurrentHeadRelation(String relation) {
        if (relation == null) return false;
        String lower = relation.trim().toLowerCase(VI_LOCALE);
        return lower.equals("chủ hộ");
    }

    public static boolean isOldHouseholdRelation(String relation) {
        if (relation == null) return false;
        String lower = relation.toLowerCase(VI_LOCALE);
        return lower.contains("chủ hộ cũ") || lower.contains("chủ cũ");
    }

    public static int relationPriority(String relation) {
        if (relation == null || relation.isBlank()) return 99;
        String lower = relation.toLowerCase(VI_LOCALE)
                .replace("(chủ cũ)", "")
                .replace("chủ hộ cũ", "chủ hộ")
                .trim();
        if (lower.startsWith("chủ hộ")) return 1;
        if (lower.startsWith("vợ") || lower.startsWith("chồng")) return 2;
        if (lower.startsWith("cụ") || lower.startsWith("kị") || lower.startsWith("kỵ")) return 3;
        if (lower.startsWith("ông") || lower.startsWith("bà")) return 4;
        if (lower.startsWith("bố") || lower.startsWith("mẹ") || lower.startsWith("cha") || lower.startsWith("má")) return 5;
        if (lower.startsWith("anh") || lower.startsWith("chị") || lower.startsWith("em")) return 6;
        if (lower.startsWith("con")) return 7;
        if (lower.startsWith("cháu")) return 8;
        return 99;
    }

    private static String normalizeEmpty(String s) {
        return (s == null || s.isBlank()) ? "" : s.trim();
    }

    private static String safeStr(String s) {
        return (s == null || s.isBlank()) ? "(trống)" : s.trim();
    }
}
