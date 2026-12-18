package com.bluemoon.fund;

import com.bluemoon.apartment.ApartmentService;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import com.bluemoon.fund.dto.FundForm;
import com.bluemoon.payment.Payment;
import com.bluemoon.payment.PaymentMethod;
import com.bluemoon.payment.Receipt;
import com.bluemoon.payment.ReceiptIssuer;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** NGƯỜI 5. Đợt quỹ tự nguyện và ghi nhận đóng góp (UC-08). */
@Service
@RequiredArgsConstructor
public class FundService {
    private final FundCampaignRepository campaigns;
    private final ApartmentService apartments;
    private final ReceiptIssuer issuer;
    private final AuditService audit;
    private final JdbcTemplate jdbc;

    @PreAuthorize("hasRole('CHAIR')")
    @Transactional
    public void create(FundForm f) {
        if (f.getEndDate().isBefore(f.getStartDate())) throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu.");
        campaigns.save(new FundCampaign(f.getName().trim(), f.getDescription(), f.getStartDate(), f.getEndDate()));
        audit.log("CAMPAIGN_CREATE", f.getName().trim());
    }

    @Transactional(readOnly = true)
    public List<FundCampaign> options() {
        return campaigns.findAllByOrderByStartDateDesc();
    }

    /** Danh sách đợt quỹ kèm trạng thái, tổng đóng góp và số hộ (không tính phiếu đã hủy). */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> overview() {
        return jdbc.queryForList("SELECT fc.id, fc.name, fc.start_date, fc.end_date, "
                + "CASE WHEN CURDATE() < fc.start_date THEN 'Chưa mở' WHEN CURDATE() > fc.end_date THEN 'Đã đóng' ELSE 'Đang mở' END AS state, "
                + "IFNULL(SUM(CASE WHEN r.status = 'ISSUED' THEN pa.amount END), 0) AS total, "
                + "COUNT(DISTINCT CASE WHEN r.status = 'ISSUED' THEN p.apartment_id END) AS households "
                + "FROM fund_campaign fc LEFT JOIN payment_allocation pa ON pa.campaign_id = fc.id "
                + "LEFT JOIN receipt r ON r.allocation_id = pa.id LEFT JOIN payment p ON p.id = pa.payment_id "
                + "GROUP BY fc.id, fc.name, fc.start_date, fc.end_date ORDER BY fc.start_date DESC");
    }

    /** Ghi nhận đóng góp: số tiền do cư dân tự nguyện quyết định, chỉ cần lớn hơn 0; đợt quỹ phải đang mở. */
    @Transactional
    public String contribute(Long campaignId, Long apartmentId, BigDecimal amount, PaymentMethod method) {
        if (amount == null || amount.signum() <= 0) throw new BusinessException("Số tiền đóng góp phải lớn hơn 0.");
        FundCampaign c = campaigns.findById(campaignId).orElseThrow(() -> new BusinessException("Chọn đợt quỹ."));
        if (!c.isOpenOn(LocalDate.now())) throw new BusinessException("Đợt quỹ chưa mở hoặc đã đóng, không nhận đóng góp.");
        Payment p = issuer.createPayment(apartments.get(apartmentId), amount, method);
        Receipt r = issuer.addAllocation(p, null, c, amount);
        audit.log("CONTRIBUTION", c.getName() + " – " + r.getReceiptNo());
        return r.getReceiptNo();
    }
}
