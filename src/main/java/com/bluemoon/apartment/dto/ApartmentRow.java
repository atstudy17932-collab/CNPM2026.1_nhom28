package com.bluemoon.apartment.dto;

import java.math.BigDecimal;

/** Một dòng trong danh sách căn hộ (kèm chủ hộ hiện tại, CCCD và ảnh đại diện). */
public record ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area,
                           String ownerName, String phone, String idNumber, String avatarUrl) {
    public ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area, String ownerName, String phone) {
        this(id, code, floorNo, area, ownerName, phone, null, null);
    }

    public ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area, String ownerName, String phone, String avatarUrl) {
        this(id, code, floorNo, area, ownerName, phone, null, avatarUrl);
    }
}
