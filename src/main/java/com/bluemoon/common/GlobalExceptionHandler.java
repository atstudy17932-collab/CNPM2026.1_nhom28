package com.bluemoon.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Biến mọi lỗi thành thông báo đỏ và quay lại trang trước đó. */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public String business(BusinessException e, HttpServletRequest req, RedirectAttributes ra) {
        return back(e.getMessage(), req, ra);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String denied(HttpServletRequest req, RedirectAttributes ra) {
        return back("Bạn không có quyền thực hiện thao tác này.", req, ra);
    }

    @ExceptionHandler(BindException.class)
    public String invalid(BindException e, HttpServletRequest req, RedirectAttributes ra) {
        var err = e.getBindingResult().getAllErrors().get(0);
        return back(err.getDefaultMessage(), req, ra);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String badParam(HttpServletRequest req, RedirectAttributes ra) {
        return back("Dữ liệu nhập không hợp lệ hoặc còn thiếu.", req, ra);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String integrity(HttpServletRequest req, RedirectAttributes ra) {
        return back("Dữ liệu bị trùng hoặc không hợp lệ.", req, ra);
    }

    private String back(String message, HttpServletRequest req, RedirectAttributes ra) {
        ra.addFlashAttribute("error", message);
        String ref = req.getHeader("Referer");
        return "redirect:" + (ref == null ? "/" : ref);
    }
}
