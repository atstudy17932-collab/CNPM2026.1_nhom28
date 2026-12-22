package com.bluemoon.account;

import com.bluemoon.account.dto.ChangePasswordForm;
import com.bluemoon.account.dto.CreateAccountForm;
import com.bluemoon.audit.AuditService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** NGƯỜI 1. Đăng nhập, đổi mật khẩu, quản lý tài khoản, nhật ký. */
@Controller
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;
    private final AuditService audit;

    @GetMapping("/login")
    public String login() {
        return "account/login";
    }

    @GetMapping("/account/password")
    public String passwordPage() {
        return "account/password";
    }

    @PostMapping("/account/password")
    public String changePassword(ChangePasswordForm form, Principal principal, RedirectAttributes ra) {
        service.changePassword(principal.getName(), form);
        ra.addFlashAttribute("msg", "Đã đổi mật khẩu.");
        return "redirect:/";
    }

    @GetMapping("/accounts")
    public String list(Model model) {
        model.addAttribute("accounts", service.findAll());
        model.addAttribute("roles", Role.values());
        return "account/list";
    }

    @PostMapping("/accounts")
    public String create(@Valid CreateAccountForm form, RedirectAttributes ra) {
        service.create(form);
        ra.addFlashAttribute("msg", "Đã tạo tài khoản. Người dùng phải đổi mật khẩu ở lần đăng nhập đầu.");
        return "redirect:/accounts";
    }

    @PostMapping("/accounts/{id}/lock")
    public String lock(@PathVariable Long id, RedirectAttributes ra) {
        service.setLocked(id, true);
        ra.addFlashAttribute("msg", "Đã khóa tài khoản.");
        return "redirect:/accounts";
    }

    @PostMapping("/accounts/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes ra) {
        service.setLocked(id, false);
        ra.addFlashAttribute("msg", "Đã mở khóa tài khoản.");
        return "redirect:/accounts";
    }

    @GetMapping("/audit")
    public String audit(Model model) {
        model.addAttribute("logs", audit.latest());
        return "account/audit";
    }
}
