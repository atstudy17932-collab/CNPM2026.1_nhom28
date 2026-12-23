package com.bluemoon.report;

import com.bluemoon.common.CsvWriter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;
import java.util.List;

/** NGƯỜI 5. Trang chủ (tổng quan) và báo cáo thống kê. */
@Controller
@RequiredArgsConstructor
public class ReportController {
    private final ReportService service;

    @GetMapping({"/", "/reports"})
    public String index(Model model) {
        model.addAttribute("o", service.overview());
        model.addAttribute("fees", service.feeRevenueByMonth());
        model.addAttribute("receivables", service.receivableByPeriod());
        model.addAttribute("funds", service.contributionsByCampaign());
        return "reports/index";
    }

    @GetMapping("/reports/fees.csv")
    public void feesCsv(HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.feeRevenueByMonth().stream()
                .map(m -> List.<Object>of(m.get("ym"), m.get("fee_name"), m.get("receipts"), m.get("total"))).toList();
        CsvWriter.write(resp, "thu_phi_theo_thang.csv", List.of("Tháng thu", "Loại phí", "Số phiếu", "Tổng thu"), rows);
    }

    @GetMapping("/reports/funds.csv")
    public void fundsCsv(HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.contributionsByCampaign().stream()
                .map(m -> List.<Object>of(m.get("name"), m.get("total"), m.get("households"), m.get("cnt"))).toList();
        CsvWriter.write(resp, "dong_gop.csv", List.of("Đợt quỹ", "Tổng đóng góp", "Số hộ", "Số lượt"), rows);
    }
}
