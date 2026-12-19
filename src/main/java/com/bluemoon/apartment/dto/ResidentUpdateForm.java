package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ResidentUpdateForm {
    private Long apartmentId;

    @Size(max = 20, message = "Số căn hộ tối đa 20 ký tự.")
    @Pattern(regexp = "^(|[A-Za-z0-9-]+)$", message = "Số căn hộ chỉ được chứa chữ cái, chữ số hoặc dấu '-'.")
    private String apartmentCode;

    @NotBlank(message = "Nhập họ tên nhân khẩu.")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "Họ tên không được chứa số hoặc ký tự đặc biệt.")
    private String fullName;

    @Pattern(regexp = "^(|0\\d{9})$", message = "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0.")
    private String phone;

    @Pattern(regexp = "^(|\\d{12})$", message = "Số CCCD phải gồm đúng 12 chữ số.")
    private String idNumber;

    @Size(max = 50, message = "Quan hệ tối đa 50 ký tự.")
    @Pattern(regexp = "^(|[\\p{L}\\s/()\\-]+)$", message = "Quan hệ không được chứa số hoặc ký tự đặc biệt.")
    private String relation;
}
