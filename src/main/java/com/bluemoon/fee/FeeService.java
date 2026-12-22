package com.bluemoon.fee;

import com.bluemoon.apartment.Apartment;
import com.bluemoon.apartment.ApartmentRepository;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.common.Money;
import com.bluemoon.fee.dto.DebtRow;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NGƯỜI 3. Loại phí, đơn giá, sinh khoản phải thu, công nợ (UC-07, UC-09).
 * Quy tắc: phí = diện tích x đơn giá hiệu lực của kỳ, làm tròn 3 chữ số thập phân (BR-06).
 */
@Service
@RequiredArgsConstructor
public class FeeService {
    private final FeeTypeRepository types;
    private final FeeRateRepository rates;
    private final FeeAssessmentRepository assessments;
    private final ApartmentRepository apartments;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<FeeType> feeTypes() {
        return types.findAll();
    }

    @Transactional(readOnly = true)
    public List<FeeRate> rates() {
        return rates.findAllByOrderByEffectiveFromDescFeeTypeIdAsc();
    }

    /** Thêm đơn giá mới. Kỳ đã tính trước đó vẫn giữ đơn giá cũ (BR-05). */
    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void addRate(Long feeTypeId, BigDecimal price, LocalDate from) {
        if (feeTypeId == null) throw new BusinessException("Chọn loại phí.");
        if (price == null || price.signum() <= 0) throw new BusinessException("Đơn giá phải lớn hơn 0.");
        if (from == null) throw new BusinessException("Nhập ngày hiệu lực.");
        FeeType t = types.findById(feeTypeId).orElseThrow(() -> new BusinessException("Không tìm thấy loại phí."));
        if (rates.existsByFeeTypeIdAndEffectiveFrom(feeTypeId, from)) {
            throw new BusinessException("Đã tồn tại đơn giá cho " + t.getName() + " từ ngày " + from + ".");
        }
        rates.save(new FeeRate(t, Money.round3(price), from));
        audit.log("RATE_ADD", t.getName() + " " + Money.round3(price) + " từ " + from);
    }

    /** Tạo khoản phải thu cho mọi căn hộ đang hoạt động. Bấm lại không tạo trùng. Trả về số khoản mới. */
    @Transactional
    public int generate(Long feeTypeId, String period) {
        if (feeTypeId == null) throw new BusinessException("Chọn loại phí.");
        String normalizedPeriod = period == null ? null : period.trim();
        YearMonth ym;
        try {
            ym = YearMonth.parse(normalizedPeriod);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessException("Kỳ thu phải có dạng yyyy-MM (ví dụ 2026-12).");
        }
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

    @Transactional(readOnly = true)
    public List<String> periods() {
        return assessments.findPeriods();
    }

    @Transactional(readOnly = true)
    public List<FeeAssessment> assessments(String period) {
        return assessments.findByPeriodOrderByApartmentCodeAscFeeTypeIdAsc(period);
    }

    @Transactional(readOnly = true)
    public List<DebtRow> debts() {
        return assessments.debtByApartment();
    }
}
