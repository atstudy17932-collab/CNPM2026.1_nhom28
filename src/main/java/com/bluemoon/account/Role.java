package com.bluemoon.account;

public enum Role {
    CHAIR("Trưởng BQT"), ACCOUNTANT("Kế toán BQT");

    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
}
