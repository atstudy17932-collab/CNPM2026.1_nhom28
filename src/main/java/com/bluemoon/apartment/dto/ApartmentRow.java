package com.bluemoon.apartment.dto;

import java.math.BigDecimal;

/** Một dòng trong danh sách căn hộ (kèm chủ hộ hiện tại, CCCD, ảnh đại diện và số nhân khẩu). */
public record ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area,
                           String ownerName, String phone, String idNumber, String avatarUrl,
                           Integer residentCount) {
    public ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area, String ownerName, String phone) {
        this(id, code, floorNo, area, ownerName, phone, null, null, 0);
    }

    public ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area, String ownerName, String phone, String avatarUrl) {
        this(id, code, floorNo, area, ownerName, phone, null, avatarUrl, 0);
    }

    public ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area,
                        String ownerName, String phone, String idNumber, String avatarUrl) {
        this(id, code, floorNo, area, ownerName, phone, idNumber, avatarUrl, 0);
    }
}
