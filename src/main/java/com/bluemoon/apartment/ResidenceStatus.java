package com.bluemoon.apartment;

public enum ResidenceStatus {
    PERMANENT("Thường trú"), TEMP_RESIDENT("Tạm trú"), TEMP_ABSENT("Tạm vắng"), MOVED_OUT("Đã chuyển đi");

    private final String label;
    ResidenceStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
