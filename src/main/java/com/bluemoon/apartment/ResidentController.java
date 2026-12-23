package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.PageResult;
import com.bluemoon.apartment.dto.ResidentForm;
import com.bluemoon.apartment.dto.ResidentUpdateForm;
import com.bluemoon.common.CsvWriter;
import com.bluemoon.common.ExcelWriter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/residents")
@RequiredArgsConstructor
public class ResidentController {
    private final ResidentService service;
    private final ApartmentService apartments;
    private final AvatarStorage avatarStorage;

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {
        List<Resident> filtered = service.search(q);
        PageResult<Resident> paged = PageResult.of(filtered, page, PageResult.DEFAULT_PAGE_SIZE);
        model.addAttribute("residents", paged.items());
        model.addAttribute("allResidents", service.search(""));
        model.addAttribute("pager", paged);
        model.addAttribute("apartments", apartments.search(""));
        model.addAttribute("statuses", ResidenceStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("today", LocalDate.now());
        return "residents/list";
    }

    @PostMapping
    public String create(@Valid ResidentForm form,
                         @RequestParam(required = false) MultipartFile avatar,
                         RedirectAttributes ra) {
        String avatarUrl = avatarStorage.store(avatar);
        service.create(form, avatarUrl);
        ra.addFlashAttribute("msg", "Đã thêm nhân khẩu.");
        return "redirect:/residents";
    }

    @GetMapping("/lookup")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> lookup(@RequestParam("key") String key) {
        return service.lookup(key)
                .map(r -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("id", r.getId());
                    body.put("residentCode", r.getResidentCode() == null ? "" : r.getResidentCode());
                    body.put("apartmentCode", r.getApartment() == null ? "" : r.getApartment().getCode());
                    body.put("fullName", r.getFullName() == null ? "" : r.getFullName());
                    body.put("phone", r.getPhone() == null ? "" : r.getPhone());
                    body.put("idNumber", r.getIdNumber() == null ? "" : r.getIdNumber());
                    body.put("relation", r.getRelation() == null ? "" : r.getRelation());
                    return ResponseEntity.ok(body);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @Valid ResidentUpdateForm form,
                         @RequestParam(required = false) MultipartFile avatar,
                         RedirectAttributes ra) {
        String avatarUrl = avatarStorage.store(avatar);
        service.update(id, form, avatarUrl);
        ra.addFlashAttribute("msg", "Đã cập nhật thông tin nhân khẩu.");
        return "redirect:/residents";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        service.delete(id);
        ra.addFlashAttribute("msg", "Đã xóa nhân khẩu khỏi căn hộ.");
        return "redirect:/residents";
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam ResidenceStatus status,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                               @RequestParam(defaultValue = "") String note, RedirectAttributes ra) {
        service.changeStatus(id, status, fromDate, toDate, note);
        ra.addFlashAttribute("msg", "Đã cập nhật trạng thái cư trú.");
        return "redirect:/residents";
    }

    @GetMapping("/{id}/history")
    public String history(@PathVariable Long id,
                          @RequestParam(defaultValue = "1") int page,
                          Model model) {
        PageResult<ResidenceHistory> paged = PageResult.of(service.history(id), page, PageResult.DEFAULT_PAGE_SIZE);
        model.addAttribute("resident", service.get(id));
        model.addAttribute("history", paged.items());
        model.addAttribute("pager", paged);
        return "residents/history";
    }

    @GetMapping("/export.csv")
    public void export(@RequestParam(defaultValue = "") String q, HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.search(q).stream()
                .map(r -> List.<Object>of(
                        r.getResidentCode() == null ? "" : r.getResidentCode(),
                        r.getFullName(),
                        r.getApartment().getCode(),
                        r.getRelation() == null ? "" : r.getRelation(),
                        r.getIdNumber() == null ? "" : r.getIdNumber(),
                        r.getStatus().getLabel()))
                .toList();
        CsvWriter.write(resp, "nhan_khau.csv", List.of("Mã cư dân", "Họ tên", "Căn hộ", "Quan hệ", "CCCD", "Cư trú"), rows);
    }

    @GetMapping("/export.xlsx")
    public void exportExcel(@RequestParam(defaultValue = "") String q, HttpServletResponse resp) throws IOException {
        List<List<Object>> rows = service.search(q).stream()
                .map(r -> List.<Object>of(
                        r.getResidentCode() == null ? "" : r.getResidentCode(),
                        r.getFullName(),
                        r.getApartment().getCode(),
                        r.getRelation() == null ? "" : r.getRelation(),
                        r.getIdNumber() == null ? "" : r.getIdNumber(),
                        r.getStatus().getLabel()))
                .toList();
        ExcelWriter.write(resp, "nhan_khau.xlsx", "Nhân khẩu",
                List.of("Mã cư dân", "Họ tên", "Căn hộ", "Quan hệ", "CCCD", "Cư trú"), rows);
    }
}
