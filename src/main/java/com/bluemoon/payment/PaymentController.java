package com.bluemoon.payment;

import com.bluemoon.apartment.ApartmentService;
import com.bluemoon.fee.FeeAssessment;
import com.bluemoon.fee.FeeService;
import com.bluemoon.payment.dto.CollectResult;
import com.bluemoon.payment.dto.PrintResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService service;
    private final ApartmentService apartments;
    private final FeeService fees;

    @GetMapping
    public String index(@RequestParam(required = false) Long apartmentId, Model model) {
        List<FeeAssessment> debts = apartmentId == null ? List.of() : service.openDebts(apartmentId);
        model.addAttribute("apartments", apartments.search(""));
        model.addAttribute("feeTypes", fees.feeTypes());
        model.addAttribute("methods", PaymentMethod.values());
        model.addAttribute("apartmentId", apartmentId);
        model.addAttribute("debts", debts);
        model.addAttribute("totalDebt", debts.stream().map(FeeAssessment::getRemaining).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("receipts", service.recent());
        return "payments/index";
    }

    @PostMapping("/collect")
    public String collect(@RequestParam Long apartmentId, @RequestParam(required = false) Long feeTypeId,
                          @RequestParam BigDecimal amount, @RequestParam PaymentMethod method, RedirectAttributes ra) {
        CollectResult r = service.collect(apartmentId, feeTypeId, amount, method);
        String extra = r.unallocated().signum() > 0 ? " Số dư " + r.unallocated() + " đ vượt công nợ nên không được ghi nhận." : "";
        ra.addFlashAttribute("msg", "Đã thu " + r.allocated() + " đ. Phiếu thu: " + String.join(", ", r.receiptNos()) + "." + extra);
        return "redirect:/payments?apartmentId=" + apartmentId;
    }

    @PostMapping("/receipts/{no}/print")
    public String print(@PathVariable String no, Model model) {
        PrintResult p = service.print(no);
        model.addAttribute("receipt", p.receipt());
        model.addAttribute("copy", p.copy());
        return "payments/receipt";
    }

    @PostMapping("/receipts/{no}/void")
    public String voidReceipt(@PathVariable String no, @RequestParam String reason, RedirectAttributes ra) {
        service.voidReceipt(no, reason);
        ra.addFlashAttribute("msg", "Đã hủy phiếu " + no + ". Công nợ được hoàn lại.");
        return "redirect:/payments";
    }
}