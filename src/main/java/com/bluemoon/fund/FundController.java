package com.bluemoon.fund;

import com.bluemoon.apartment.ApartmentService;
import com.bluemoon.fund.dto.FundForm;
import com.bluemoon.payment.PaymentMethod;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/funds")
@RequiredArgsConstructor
public class FundController {
    private final FundService service;
    private final ApartmentService apartments;

    @GetMapping
    public String index(Model model) {
        model.addAttribute("overview", service.overview());
        model.addAttribute("campaigns", service.options());
        model.addAttribute("apartments", apartments.search(""));
        model.addAttribute("methods", PaymentMethod.values());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("nextMonth", LocalDate.now().plusMonths(1));
        return "funds/index";
    }

    @PostMapping
    public String create(@Valid FundForm form, RedirectAttributes ra) {
        service.create(form);
        ra.addFlashAttribute("msg", "Đã tạo đợt quỹ.");
        return "redirect:/funds";
    }

    @PostMapping("/contribute")
    public String contribute(@RequestParam Long campaignId, @RequestParam Long apartmentId,
                             @RequestParam BigDecimal amount, @RequestParam PaymentMethod method, RedirectAttributes ra) {
        String no = service.contribute(campaignId, apartmentId, amount, method);
        ra.addFlashAttribute("msg", "Đã ghi nhận đóng góp. Phiếu thu: " + no + ".");
        return "redirect:/funds";
    }
}
