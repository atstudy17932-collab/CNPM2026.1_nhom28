package com.bluemoon.fee;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Controller
@RequestMapping("/fees")
@RequiredArgsConstructor
public class FeeController {
    private final FeeService service;

    @GetMapping
    public String index(@RequestParam(required = false) String period, Model model) {
        List<String> periods = service.periods();
        String selected = period != null ? period : (periods.isEmpty() ? null : periods.get(0));
        model.addAttribute("types", service.feeTypes());
        model.addAttribute("rates", service.rates());
        model.addAttribute("periods", periods);
        model.addAttribute("period", selected);
        model.addAttribute("assessments", selected == null ? List.of() : service.assessments(selected));
        model.addAttribute("debts", service.debts());
        model.addAttribute("thisMonth", YearMonth.now().toString());
        model.addAttribute("firstDay", LocalDate.now().withDayOfMonth(1));
        return "fees/index";
    }

    @PostMapping("/rates")
    public String addRate(@RequestParam Long feeTypeId, @RequestParam BigDecimal price,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, RedirectAttributes ra) {
        service.addRate(feeTypeId, price, from);
        ra.addFlashAttribute("msg", "Đã lưu đơn giá mới.");
        return "redirect:/fees";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam Long feeTypeId, @RequestParam String period, RedirectAttributes ra) {
        int n = service.generate(feeTypeId, period);
        ra.addFlashAttribute("msg", "Đã tạo " + n + " khoản phải thu mới (khoản đã có được bỏ qua).");
        return "redirect:/fees?period=" + period;
    }
}
