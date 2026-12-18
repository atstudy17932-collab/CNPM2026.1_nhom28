package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.ResidenceStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter @Setter
public class ResidentForm {
    @NotNull(message = "Chọn căn hộ.")
    private Long apartmentId;

    @NotBlank(message = "Nhập họ tên nhân khẩu.")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "Họ tên không được chứa số hoặc ký tự đặc biệt.")
    private String fullName;

    @Pattern(regexp = "^(|\\d{12})$", message = "Số CCCD phải gồm đúng 12 chữ số.")
    private String idNumber;

    @Size(max = 50, message = "Quan hệ tối đa 50 ký tự.")
    @Pattern(regexp = "^(|[\\p{L}\\s/()\\-]+)$", message = "Quan hệ không được chứa số hoặc ký tự đặc biệt.")
    private String relation;

    @NotNull(message = "Chọn trạng thái cư trú.")
    private ResidenceStatus status;

    @NotNull(message = "Nhập ngày bắt đầu.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;
}
