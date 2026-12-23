package com.bluemoon.fee;

import com.bluemoon.common.BusinessException;
import com.bluemoon.fee.dto.DebtRow;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/fees")
@RequiredArgsConstructor
public class FeeController {
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final FeeService service;
    private final DebtExcelExporter excelExporter;

    @GetMapping
    public String index(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) String room,
            @RequestParam(required = false) Long feeTypeId,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(required = false, defaultValue = "ALL") String debtFilter,
            @RequestParam(required = false) String debtPeriod,
            @RequestParam(required = false) String lookupRoom,
            @RequestParam(required = false) String lookupPeriod,
            Model model) {

        String thisMonth = YearMonth.now().toString();
        List<String> periods = service.periods();
        String selectedPeriod = (period != null && !period.isBlank())
                ? period
                : (periods.isEmpty() ? null : periods.get(0));
        String effectiveDebtPeriod = (debtPeriod != null && !debtPeriod.isBlank()) ? debtPeriod : thisMonth;
        String effectiveLookupPeriod = (lookupPeriod != null && !lookupPeriod.isBlank()) ? lookupPeriod : thisMonth;

        model.addAttribute("types", service.feeTypes());
        model.addAttribute("rates", service.rates());
        model.addAttribute("periods", periods);
        model.addAttribute("period", selectedPeriod);
        model.addAttribute("room", room == null ? "" : room.trim());
        model.addAttribute("feeTypeId", feeTypeId);
        model.addAttribute("status", status);
        model.addAttribute("assessments", selectedPeriod == null
                ? List.of()
                : service.assessments(selectedPeriod, room, feeTypeId, status));

        model.addAttribute("debtFilter", debtFilter);
        model.addAttribute("debtPeriod", effectiveDebtPeriod);
        model.addAttribute("debts", service.debts(debtFilter, effectiveDebtPeriod));

        model.addAttribute("lookupRoom", lookupRoom == null ? "" : lookupRoom.trim());
        model.addAttribute("lookupPeriod", effectiveLookupPeriod);
        if (lookupRoom != null && !lookupRoom.isBlank()) {
            try {
                model.addAttribute("roomSummary", service.lookupRoomFee(lookupRoom, effectiveLookupPeriod));
            } catch (BusinessException ex) {
                model.addAttribute("lookupError", ex.getMessage());
            }
        }

        model.addAttribute("thisMonth", thisMonth);
        model.addAttribute("firstDay", LocalDate.now().withDayOfMonth(1));
        return "fees/index";
    }

    /** FR-011 / UC-07: Thêm loại phí mới (chỉ CHAIR). */
    @PostMapping("/types")
    public String addFeeType(@RequestParam String code, @RequestParam String name, RedirectAttributes ra) {
        service.createFeeType(code, name);
        ra.addFlashAttribute("msg", "Đã thêm loại phí mới.");
        return "redirect:/fees";
    }

    /** FR-011 / UC-07: Cập nhật loại phí (chỉ CHAIR). */
    @PostMapping("/types/{id}")
    public String updateFeeType(@PathVariable Long id, @RequestParam String code,
                                @RequestParam String name, RedirectAttributes ra) {
        service.updateFeeType(id, code, name);
        ra.addFlashAttribute("msg", "Đã cập nhật loại phí.");
        return "redirect:/fees";
    }

    /** US-012 AC-3 / BR-04: Lưu đơn giá mới, có bước cảnh báo & xác nhận nếu ngoài khoảng tham chiếu. */
    @PostMapping("/rates")
    public String addRate(@RequestParam Long feeTypeId,
                          @RequestParam BigDecimal price,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(defaultValue = "false") boolean confirmed,
                          RedirectAttributes ra) {
        try {
            service.addRate(feeTypeId, price, from, confirmed);
            ra.addFlashAttribute("msg", confirmed
                    ? "Đã xác nhận và lưu đơn giá ngoài khoảng tham chiếu."
                    : "Đã lưu đơn giá mới.");
        } catch (RateOutOfRangeException ex) {
            ra.addFlashAttribute("rateWarning", ex.getMessage());
            ra.addFlashAttribute("pendingFeeTypeId", ex.getFeeTypeId());
            ra.addFlashAttribute("pendingPrice", ex.getUnitPrice().toPlainString());
            ra.addFlashAttribute("pendingFrom", ex.getEffectiveFrom().toString());
        }
        return "redirect:/fees";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam Long feeTypeId, @RequestParam String period, RedirectAttributes ra) {
        int n = service.generate(feeTypeId, period);
        ra.addFlashAttribute("msg", "Đã tạo " + n + " khoản phải thu mới (khoản đã có được bỏ qua).");
        return "redirect:/fees?period=" + UriUtils.encodeQueryParam(period.trim(), StandardCharsets.UTF_8);
    }

    /** US-004 / FR-014, FR-015: Tính phí kỳ này cho riêng một phòng. */
    @PostMapping("/lookup/generate")
    public String generateForRoom(@RequestParam String lookupRoom,
                                  @RequestParam String lookupPeriod,
                                  RedirectAttributes ra) {
        int n = service.generateForApartment(lookupRoom, lookupPeriod);
        ra.addFlashAttribute("msg", "Đã tạo " + n + " khoản phải thu kỳ " + lookupPeriod.trim()
                + " cho phòng " + lookupRoom.trim() + " (khoản đã có được bỏ qua).");
        return "redirect:/fees?lookupRoom=" + UriUtils.encodeQueryParam(lookupRoom.trim(), StandardCharsets.UTF_8)
                + "&lookupPeriod=" + UriUtils.encodeQueryParam(lookupPeriod.trim(), StandardCharsets.UTF_8);
    }

    /** FR-026 & NFR-012: Xuất danh sách công nợ ra file .xlsx (Apache POI). */
    @GetMapping("/debts/export")
    public ResponseEntity<byte[]> exportDebts(
            @RequestParam(required = false, defaultValue = "ALL") String debtFilter,
            @RequestParam(required = false) String debtPeriod) {
        List<DebtRow> rows = service.debts(debtFilter, debtPeriod);
        String label = filterLabel(debtFilter, debtPeriod);
        LocalDate today = LocalDate.now();
        byte[] content = excelExporter.export(rows, label, today);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_MEDIA_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("cong-no-bluemoon-" + FILE_DATE.format(today) + ".xlsx")
                .build());
        return ResponseEntity.ok().headers(headers).body(content);
    }

    private String filterLabel(String debtFilter, String debtPeriod) {
        String mode = debtFilter == null ? "ALL" : debtFilter.trim().toUpperCase(Locale.ROOT);
        return switch (mode) {
            case "UNPAID_THIS_MONTH" -> "Chưa nộp tháng hiện tại (" + YearMonth.now() + ")";
            case "BY_PERIOD" -> "Còn nợ kỳ " + ((debtPeriod == null || debtPeriod.isBlank()) ? YearMonth.now() : debtPeriod);
            case "OVERDUE" -> "Chỉ căn hộ nợ quá 3 tháng";
            default -> "Tất cả căn hộ còn nợ";
        };
    }
}
