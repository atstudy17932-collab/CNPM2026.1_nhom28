package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.ResidenceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter @Setter
public class ResidentForm {
    @NotNull(message = "Chọn căn hộ.")
    private Long apartmentId;
    @NotBlank(message = "Nhập họ tên nhân khẩu.")
    private String fullName;
    private String idNumber;
    private String relation;
    @NotNull(message = "Chọn trạng thái cư trú.")
    private ResidenceStatus status;
    @NotNull(message = "Nhập ngày bắt đầu.") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;
}
