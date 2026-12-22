package com.bluemoon.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Điều hướng tạm trang chủ "/" về "/fees" để test nhánh fee sau khi đăng nhập.
 * TODO: Xóa file này khi gộp nhánh Người 5 (ReportController đã map "/").
 */
@Controller
public class HomeRedirectController {
    @GetMapping("/")
    public String home() {
        return "redirect:/fees";
    }
}
