package com.bluemoon.apartment.dto;

import java.math.BigDecimal;

/** Một dòng trong danh sách căn hộ (kèm chủ hộ hiện tại). */
public record ApartmentRow(Long id, String code, Integer floorNo, BigDecimal area, String ownerName, String phone) {}
