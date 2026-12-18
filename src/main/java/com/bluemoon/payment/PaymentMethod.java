package com.bluemoon.payment;

public enum PaymentMethod {
    CASH("Tiền mặt"), BANK("Chuyển khoản");

    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}