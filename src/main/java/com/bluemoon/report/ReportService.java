package com.bluemoon.report;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** NGƯỜI 5. Thống kê (UC-12, UC-13). Chỉ đọc dữ liệu. Phiếu đã hủy không được tính. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    private final JdbcTemplate jdbc;

    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("apartments", jdbc.queryForObject("SELECT COUNT(*) FROM apartment WHERE active = 1", Long.class));
        m.put("residents", jdbc.queryForObject("SELECT COUNT(*) FROM resident WHERE status <> 'MOVED_OUT'", Long.class));
        m.put("feeCollected", jdbc.queryForObject("SELECT IFNULL(SUM(pa.amount),0) FROM receipt r JOIN payment_allocation pa ON pa.id = r.allocation_id "
                + "WHERE r.status = 'ISSUED' AND pa.assessment_id IS NOT NULL", BigDecimal.class));
        m.put("debt", jdbc.queryForObject("SELECT IFNULL(SUM(amount - paid_amount),0) FROM fee_assessment", BigDecimal.class));
        m.put("fundCollected", jdbc.queryForObject("SELECT IFNULL(SUM(pa.amount),0) FROM receipt r JOIN payment_allocation pa ON pa.id = r.allocation_id "
                + "WHERE r.status = 'ISSUED' AND pa.campaign_id IS NOT NULL", BigDecimal.class));
        return m;
    }

    /** Thu phí theo tháng thu và loại phí. */
    public List<Map<String, Object>> feeRevenueByMonth() {
        return jdbc.queryForList("SELECT DATE_FORMAT(r.issued_at, '%Y-%m') AS ym, t.name AS fee_name, COUNT(*) AS receipts, SUM(pa.amount) AS total "
                + "FROM receipt r JOIN payment_allocation pa ON pa.id = r.allocation_id "
                + "JOIN fee_assessment fa ON fa.id = pa.assessment_id JOIN fee_type t ON t.id = fa.fee_type_id "
                + "WHERE r.status = 'ISSUED' GROUP BY DATE_FORMAT(r.issued_at, '%Y-%m'), t.name "
                + "ORDER BY DATE_FORMAT(r.issued_at, '%Y-%m') DESC, t.name");
    }

    /** Công nợ theo kỳ: phải thu, đã thu, còn nợ. */
    public List<Map<String, Object>> receivableByPeriod() {
        return jdbc.queryForList("SELECT period, SUM(amount) AS receivable, SUM(paid_amount) AS paid, SUM(amount - paid_amount) AS debt "
                + "FROM fee_assessment GROUP BY period ORDER BY period DESC");
    }

    /** Đóng góp theo từng đợt quỹ: tổng tiền, số hộ, số lượt (không tính phiếu đã hủy). */
    public List<Map<String, Object>> contributionsByCampaign() {
        return jdbc.queryForList("SELECT fc.name AS name, "
                + "IFNULL(SUM(CASE WHEN r.id IS NOT NULL THEN pa.amount END), 0) AS total, "
                + "COUNT(DISTINCT CASE WHEN r.id IS NOT NULL THEN p.apartment_id END) AS households, "
                + "COUNT(r.id) AS cnt "
                + "FROM fund_campaign fc LEFT JOIN payment_allocation pa ON pa.campaign_id = fc.id "
                + "LEFT JOIN receipt r ON r.allocation_id = pa.id AND r.status = 'ISSUED' "
                + "LEFT JOIN payment p ON p.id = pa.payment_id "
                + "GROUP BY fc.id, fc.name, fc.start_date ORDER BY fc.start_date DESC");
    }
}
