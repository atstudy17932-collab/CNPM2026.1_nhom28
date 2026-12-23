package com.bluemoon.common;

/** Lỗi nghiệp vụ: thông báo tiếng Việt được hiển thị cho người dùng. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
