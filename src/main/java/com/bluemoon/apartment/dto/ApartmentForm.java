package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class ApartmentForm {
    @NotBlank(message = "Nhập số căn hộ.")
    @Size(max = 20, message = "Số căn hộ tối đa 20 ký tự.")
    @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "Số căn hộ chỉ gồm chữ, số hoặc dấu '-'.")
    private String code;

    @NotNull(message = "Nhập tầng.")
    @Min(value = 0, message = "Tầng không hợp lệ.")
    @Max(value = 100, message = "Tầng không hợp lệ.")
    private Integer floorNo;

    @NotNull(message = "Nhập diện tích.")
    @DecimalMin(value = "0.01", message = "Diện tích phải lớn hơn 0.")
    @DecimalMax(value = "10000.00", message = "Diện tích không hợp lệ.")
    private BigDecimal area;

    @NotBlank(message = "Nhập tên chủ hộ.")
    @Size(max = 100, message = "Tên chủ hộ tối đa 100 ký tự.")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "Tên chủ hộ không được chứa số hoặc ký tự đặc biệt.")
    private String ownerName;

    @Pattern(regexp = "^(|0\\d{9})$", message = "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0.")
    private String phone;

    @Pattern(regexp = "^(|\\d{12})$", message = "Số CCCD phải gồm đúng 12 chữ số.")
    private String idNumber;
}
