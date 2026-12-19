package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ApartmentForm;
import com.bluemoon.apartment.dto.ApartmentRow;
import com.bluemoon.apartment.dto.PageResult;
import com.bluemoon.common.CsvWriter;
import com.bluemoon.common.ExcelWriter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/apartments")
@RequiredArgsConstructor
public class ApartmentController {
    private final ApartmentService service;
    private final AvatarStorage avatarStorage;

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {
        List<ApartmentRow> all = service.search(q);
        PageResult<ApartmentRow> paged = PageResult.of(all, page, PageResult.DEFAULT_PAGE_SIZE);
        model.addAttribute("rows", paged.items());
        model.addAttribute("allApartments", service.search(""));
        model.addAttribute("pager", paged);
        model.addAttribute("q", q);
        return "apartments/list";
    }

    @PostMapping
    public String create(@Valid ApartmentForm form,
                         @RequestParam(required = false) MultipartFile avatar,
                         RedirectAttributes ra) {
        String avatarUrl = avatarStorage.store(avatar);
        service.create(form, avatarUrl);
        ra.addFlashAttribute("msg", "Đã thêm căn hộ " + form.getCode().trim() + ".");
        return "redirect:/apartments";
    }

    @PostMapping("/{id}/avatar")
    public String updateAvatar(@PathVariable Long id,
                               @RequestParam("avatar") MultipartFile avatar,
                               RedirectAttributes ra) {
        String avatarUrl = avatarStorage.store(avatar);
        service.updateAvatar(id, avatarUrl);
        ra.addFlashAttribute("msg", "Đã cập nhật ảnh đại diện căn hộ.");
        return "redirect:/apartments";
    }

    @PostMapping("/{id}/owner")
    public String changeOwner(@PathVariable Long id, @RequestParam String ownerName,
                              @RequestParam(defaultValue = "") String phone,
                              @RequestParam(defaultValue = "") String idNumber,
                              RedirectAttributes ra) {
        service.changeOwner(id, ownerName, phone, idNumber);
        ra.addFlashAttribute("msg", "Đã đổi chủ hộ. Hồ sơ chủ cũ được giữ lại và đồng bộ sang nhân khẩu.");
        return "redirect:/apartments";
    }

    @GetMapping("/{id}/owners")
    public String owners(@PathVariable Long id,
                         @RequestParam(defaultValue = "1") int page,
                         Model model) {
        PageResult<ApartmentOwner> paged = PageResult.of(service.ownerHistory(id), page, PageResult.DEFAULT_PAGE_SIZE);
        model.addAttribute("apartment", service.get(id));
        model.addAttribute("owners", paged.items());
        model.addAttribute("pager", paged);
        return "apartments/owners";
    }

    @GetMapping("/export.csv")
    public void exportCsv(@RequestParam(defaultValue = "") String q, HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.search(q).stream()
                .map(a -> List.<Object>of(
                        a.code(),
                        a.floorNo(),
                        a.area(),
                        a.residentCount() == null ? 0 : a.residentCount(),
                        a.ownerName() == null ? "" : a.ownerName(),
                        a.phone() == null ? "" : a.phone(),
                        a.idNumber() == null ? "" : a.idNumber()))
                .toList();
        CsvWriter.write(resp, "can_ho.csv", List.of("Số căn hộ", "Tầng", "Diện tích (m2)", "Nhân khẩu", "Chủ hộ", "SĐT", "CCCD"), rows);
    }

    @GetMapping("/export.xlsx")
    public void exportExcel(@RequestParam(defaultValue = "") String q, HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.search(q).stream()
                .map(a -> List.<Object>of(
                        a.code(),
                        a.floorNo(),
                        a.area(),
                        a.residentCount() == null ? 0 : a.residentCount(),
                        a.ownerName() == null ? "" : a.ownerName(),
                        a.phone() == null ? "" : a.phone(),
                        a.idNumber() == null ? "" : a.idNumber()))
                .toList();
        ExcelWriter.write(resp, "can_ho.xlsx", "Căn hộ",
                List.of("Số căn hộ", "Tầng", "Diện tích (m2)", "Nhân khẩu", "Chủ hộ", "SĐT", "CCCD"), rows);
    }
}
