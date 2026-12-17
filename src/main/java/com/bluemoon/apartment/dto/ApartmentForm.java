package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class ApartmentForm {
    @NotBlank(message = "Nhập số căn hộ.")
    private String code;
    @NotNull(message = "Nhập tầng.") @Min(value = 0, message = "Tầng không hợp lệ.")
    private Integer floorNo;
    @NotNull(message = "Nhập diện tích.") @DecimalMin(value = "0.01", message = "Diện tích phải lớn hơn 0.")
    private BigDecimal area;
    @NotBlank(message = "Nhập tên chủ hộ.")
    private String ownerName;
    private String phone;
}
