package com.bluemoon.fee;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.apartment.ApartmentRepository;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.common.Money;
import com.bluemoon.fee.dto.DebtRow;
import com.bluemoon.fee.dto.RoomFeeSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * NGƯỜI 3. Loại phí, đơn giá, sinh khoản phải thu, tra cứu theo phòng, công nợ (UC-07, UC-09).
 * Quy tắc:
 * - BR-04: cảnh báo đơn giá ngoài khoảng tham chiếu (SERVICE: 2.500–16.500; MGMT: >= 7.000).
 * - BR-05: kỳ đã tính trước đó giữ nguyên đơn giá cũ.
 * - BR-06: phí = diện tích x đơn giá hiệu lực của kỳ, làm tròn 3 chữ số thập phân.
 */
@Service
@RequiredArgsConstructor
public class FeeService {
    public static final BigDecimal SERVICE_MIN = new BigDecimal("2500");
    public static final BigDecimal SERVICE_MAX = new BigDecimal("16500");
    public static final BigDecimal MGMT_MIN = new BigDecimal("7000");

    private final FeeTypeRepository types;
    private final FeeRateRepository rates;
    private final FeeAssessmentRepository assessments;
    private final ApartmentRepository apartments;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<FeeType> feeTypes() {
        return types.findAllByOrderByIdAsc();
    }

    /** FR-011 / UC-07: Thêm loại phí mới (chỉ Trưởng BQT). */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public FeeType createFeeType(String code, String name) {
        String normalizedCode = normalizeFeeTypeCode(code);
        String normalizedName = normalizeFeeTypeName(name);
        if (types.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BusinessException("Mã loại phí '" + normalizedCode + "' đã tồn tại.");
        }
        FeeType saved = types.save(new FeeType(normalizedCode, normalizedName));
        audit.log("FEE_TYPE_ADD", normalizedCode + " - " + normalizedName);
        return saved;
    }

    /** FR-011 / UC-07: Cập nhật loại phí (chỉ Trưởng BQT). */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public FeeType updateFeeType(Long id, String code, String name) {
        if (id == null) throw new BusinessException("Thiếu mã định danh loại phí.");
        FeeType existing = types.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy loại phí."));
        String normalizedCode = normalizeFeeTypeCode(code);
        String normalizedName = normalizeFeeTypeName(name);
        if (types.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new BusinessException("Mã loại phí '" + normalizedCode + "' đã tồn tại.");
        }
        existing.setCode(normalizedCode);
        existing.setName(normalizedName);
        FeeType saved = types.save(existing);
        audit.log("FEE_TYPE_UPDATE", "#" + id + " -> " + normalizedCode + " - " + normalizedName);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<FeeRate> rates() {
        return rates.findAllByOrderByEffectiveFromDescFeeTypeIdAsc();
    }

    /**
     * US-012 AC-3 / BR-04: Kiểm tra đơn giá có nằm ngoài khoảng tham chiếu hay không.
     * Trả về thông báo cảnh báo nếu ngoài khoảng, hoặc null nếu hợp lệ.
     */
    public String rateRangeWarning(FeeType type, BigDecimal price) {
        if (type == null || type.getCode() == null || price == null) return null;
        String code = type.getCode().trim().toUpperCase(Locale.ROOT);
        if ("SERVICE".equals(code)) {
            if (price.compareTo(SERVICE_MIN) < 0 || price.compareTo(SERVICE_MAX) > 0) {
                return "Đơn giá " + price.stripTrailingZeros().toPlainString()
                        + " đ/m² cho " + type.getName()
                        + " nằm ngoài khoảng tham chiếu (2.500 – 16.500 đ/m²/tháng). Vui lòng xác nhận nếu vẫn muốn áp dụng.";
            }
        } else if ("MGMT".equals(code)) {
            if (price.compareTo(MGMT_MIN) < 0) {
                return "Đơn giá " + price.stripTrailingZeros().toPlainString()
                        + " đ/m² cho " + type.getName()
                        + " thấp hơn mức tham chiếu tối thiểu (>= 7.000 đ/m²/tháng). Vui lòng xác nhận nếu vẫn muốn áp dụng.";
            }
        }
        return null;
    }

    /** Thêm đơn giá mới (mặc định yêu cầu kiểm tra khoảng tham chiếu BR-04). */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void addRate(Long feeTypeId, BigDecimal price, LocalDate from) {
        addRate(feeTypeId, price, from, false);
    }

    /**
     * Thêm đơn giá mới. Kỳ đã tính trước đó vẫn giữ đơn giá cũ (BR-05).
     * Nếu ngoài khoảng tham chiếu BR-04 và chưa xác nhận ({@code confirmed == false}) sẽ ném {@link RateOutOfRangeException}.
     */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void addRate(Long feeTypeId, BigDecimal price, LocalDate from, boolean confirmed) {
        if (feeTypeId == null) throw new BusinessException("Chọn loại phí.");
        if (price == null || price.signum() <= 0) throw new BusinessException("Đơn giá phải lớn hơn 0.");
        if (from == null) throw new BusinessException("Nhập ngày hiệu lực.");
        FeeType t = types.findById(feeTypeId).orElseThrow(() -> new BusinessException("Không tìm thấy loại phí."));
        if (rates.existsByFeeTypeIdAndEffectiveFrom(feeTypeId, from)) {
            throw new BusinessException("Đã tồn tại đơn giá cho " + t.getName() + " từ ngày " + from + ".");
        }
        BigDecimal rounded = Money.round3(price);
        String warning = rateRangeWarning(t, rounded);
        if (warning != null && !confirmed) {
            throw new RateOutOfRangeException(feeTypeId, rounded, from, warning);
        }
        rates.save(new FeeRate(t, rounded, from));
        String note = warning != null ? " [Xác nhận ngoài khoảng tham chiếu]" : "";
        audit.log("RATE_ADD", t.getName() + " " + rounded + " từ " + from + note);
    }

    /** Tạo khoản phải thu cho mọi căn hộ đang hoạt động. Bấm lại không tạo trùng. Trả về số khoản mới. */
    @Transactional
    public int generate(Long feeTypeId, String period) {
        if (feeTypeId == null) throw new BusinessException("Chọn loại phí.");
        YearMonth ym = parsePeriod(period);
        String normalizedPeriod = ym.toString();
        FeeType type = types.findById(feeTypeId).orElseThrow(() -> new BusinessException("Không tìm thấy loại phí."));
        FeeRate rate = rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                        feeTypeId, ym.atEndOfMonth())
                .orElseThrow(() -> new BusinessException("Chưa có đơn giá hiệu lực cho kỳ " + normalizedPeriod + "."));
        Set<Long> existing = new HashSet<>(assessments.findApartmentIds(feeTypeId, normalizedPeriod));
        int created = 0;
        for (Apartment a : apartments.findByActiveTrueOrderByCode()) {
            if (existing.contains(a.getId())) continue;
            if (a.getArea() == null || a.getArea().signum() <= 0) continue;
            FeeAssessment f = new FeeAssessment();
            f.setApartment(a);
            f.setFeeType(type);
            f.setPeriod(normalizedPeriod);
            f.setAmount(Money.round3(a.getArea().multiply(rate.getUnitPrice())));
            assessments.save(f);
            created++;
        }
        audit.log("ASSESS_GENERATE", type.getName() + " kỳ " + normalizedPeriod + ": " + created + " khoản");
        return created;
    }

    /**
     * US-004 / FR-014, FR-015: Tính và sinh các khoản phải thu còn thiếu cho một phòng cụ thể trong kỳ.
     * Tính với mọi loại phí đã có đơn giá hiệu lực tại kỳ đó.
     */
    @Transactional
    public int generateForApartment(String roomCode, String period) {
        Apartment apartment = findApartmentOrThrow(roomCode);
        if (!apartment.isActive()) {
            throw new BusinessException("Căn hộ " + apartment.getCode() + " hiện không còn hoạt động.");
        }
        if (apartment.getArea() == null || apartment.getArea().signum() <= 0) {
            throw new BusinessException("Căn hộ " + apartment.getCode() + " chưa có diện tích hợp lệ.");
        }
        YearMonth ym = parsePeriod(period);
        String normalizedPeriod = ym.toString();
        List<FeeType> allTypes = types.findAllByOrderByIdAsc();
        int created = 0;
        for (FeeType type : allTypes) {
            if (assessments.existsByApartmentIdAndFeeTypeIdAndPeriod(apartment.getId(), type.getId(), normalizedPeriod)) {
                continue;
            }
            FeeRate rate = rates.findFirstByFeeTypeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDescIdDesc(
                    type.getId(), ym.atEndOfMonth()).orElse(null);
            if (rate == null) continue;
            FeeAssessment f = new FeeAssessment();
            f.setApartment(apartment);
            f.setFeeType(type);
            f.setPeriod(normalizedPeriod);
            f.setAmount(Money.round3(apartment.getArea().multiply(rate.getUnitPrice())));
            assessments.save(f);
            created++;
        }
        audit.log("ASSESS_GENERATE_ROOM", apartment.getCode() + " kỳ " + normalizedPeriod + ": " + created + " khoản");
        return created;
    }

    /**
     * US-003 & US-004 / FR-014, FR-015: Tra cứu & tính tổng thanh toán theo số phòng.
     * Hiển thị rõ Nợ cũ (kỳ < period) + Phí kỳ này (kỳ == period) = Tổng thanh toán.
     */
    @Transactional(readOnly = true)
    public RoomFeeSummary lookupRoomFee(String roomCode, String period) {
        Apartment apartment = findApartmentOrThrow(roomCode);
        YearMonth targetYm = (period == null || period.isBlank()) ? YearMonth.now() : parsePeriod(period);
        String targetPeriod = targetYm.toString();

        List<FeeAssessment> openDebts = assessments.findOpenDebts(apartment.getId());
        List<FeeAssessment> previousDebts = openDebts.stream()
                .filter(f -> f.getPeriod().compareTo(targetPeriod) < 0)
                .toList();
        List<FeeAssessment> currentItems = assessments.findByApartmentIdAndPeriodOrderByFeeTypeIdAsc(
                apartment.getId(), targetPeriod);

        BigDecimal previousDebt = previousDebts.stream()
                .map(FeeAssessment::getRemaining)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal currentPeriodFee = currentItems.stream()
                .map(FeeAssessment::getRemaining)
                .filter(r -> r.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDue = Money.round3(previousDebt.add(currentPeriodFee));

        YearMonth now = YearMonth.now();
        boolean overdue = openDebts.stream()
                .map(FeeAssessment::getPeriod)
                .anyMatch(p -> ChronoUnit.MONTHS.between(YearMonth.parse(p), now) > 3);

        return new RoomFeeSummary(
                apartment,
                targetPeriod,
                previousDebts,
                currentItems,
                Money.round3(previousDebt),
                Money.round3(currentPeriodFee),
                totalDue,
                overdue
        );
    }

    @Transactional(readOnly = true)
    public List<String> periods() {
        return assessments.findPeriods();
    }

    @Transactional(readOnly = true)
    public List<FeeAssessment> assessments(String period) {
        return assessments.findByPeriodOrderByApartmentCodeAscFeeTypeIdAsc(period);
    }

    /** Lọc bảng khoản phải thu theo mã phòng, loại phí và trạng thái (US-007). */
    @Transactional(readOnly = true)
    public List<FeeAssessment> assessments(String period, String room, Long feeTypeId, String status) {
        if (period == null || period.isBlank()) return List.of();
        String roomFilter = room == null ? "" : room.trim().toLowerCase(Locale.ROOT);
        String statusFilter = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);

        return assessments.findByPeriodOrderByApartmentCodeAscFeeTypeIdAsc(period).stream()
                .filter(a -> roomFilter.isEmpty()
                        || a.getApartment().getCode().toLowerCase(Locale.ROOT).contains(roomFilter))
                .filter(a -> feeTypeId == null || feeTypeId.equals(a.getFeeType().getId()))
                .filter(a -> matchesStatus(a, statusFilter))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DebtRow> debts() {
        return assessments.debtByApartment();
    }

    /**
     * US-007 / FR-023: Lọc danh sách công nợ:
     * - ALL: tất cả căn hộ còn nợ
     * - UNPAID_THIS_MONTH: chưa nộp đủ tháng hiện tại
     * - BY_PERIOD: còn nợ trong kỳ debtPeriod (yyyy-MM)
     * - OVERDUE: chỉ căn hộ nợ quá 3 tháng
     */
    @Transactional(readOnly = true)
    public List<DebtRow> debts(String filter, String debtPeriod) {
        String mode = (filter == null || filter.isBlank()) ? "ALL" : filter.trim().toUpperCase(Locale.ROOT);
        return switch (mode) {
            case "UNPAID_THIS_MONTH" -> assessments.debtByApartmentForPeriod(YearMonth.now().toString());
            case "BY_PERIOD" -> {
                String p = (debtPeriod == null || debtPeriod.isBlank())
                        ? YearMonth.now().toString()
                        : parsePeriod(debtPeriod).toString();
                yield assessments.debtByApartmentForPeriod(p);
            }
            case "OVERDUE" -> assessments.debtByApartment().stream().filter(DebtRow::overdue).toList();
            default -> assessments.debtByApartment();
        };
    }

    private Apartment findApartmentOrThrow(String roomCode) {
        if (roomCode == null || roomCode.isBlank()) {
            throw new BusinessException("Nhập số phòng cần tra cứu.");
        }
        String trimmed = roomCode.trim();
        return apartments.findByCodeIgnoreCase(trimmed)
                .orElseThrow(() -> new BusinessException("Không tìm thấy căn hộ có mã phòng '" + trimmed + "'."));
    }

    private YearMonth parsePeriod(String period) {
        String normalizedPeriod = period == null ? null : period.trim();
        try {
            return YearMonth.parse(normalizedPeriod);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessException("Kỳ thu phải có dạng yyyy-MM (ví dụ 2026-12).");
        }
    }

    private String normalizeFeeTypeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException("Nhập mã loại phí.");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() < 2 || normalized.length() > 20 || !normalized.matches("[A-Z0-9_]+")) {
            throw new BusinessException("Mã loại phí gồm 2–20 ký tự chữ in hoa, số hoặc gạch dưới.");
        }
        return normalized;
    }

    private String normalizeFeeTypeName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Nhập tên loại phí.");
        }
        String normalized = name.trim();
        if (normalized.length() > 100) {
            throw new BusinessException("Tên loại phí tối đa 100 ký tự.");
        }
        return normalized;
    }

    private boolean matchesStatus(FeeAssessment a, String statusFilter) {
        return switch (statusFilter) {
            case "UNPAID" -> a.getPaidAmount().signum() == 0 && a.getAmount().signum() > 0;
            case "PARTIAL" -> a.getPaidAmount().signum() > 0 && a.getPaidAmount().compareTo(a.getAmount()) < 0;
            case "PAID" -> a.getPaidAmount().compareTo(a.getAmount()) >= 0;
            default -> true;
        };
    }
}
