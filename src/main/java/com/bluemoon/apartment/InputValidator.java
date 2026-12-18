package com.bluemoon.apartment;

import com.bluemoon.common.BusinessException;

import java.util.regex.Pattern;

/**
 * Quy tắc kiểm tra an toàn dữ liệu đầu vào cho module Căn hộ & Nhân khẩu (Người 2).
 */
public final class InputValidator {
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9}$");
    private static final Pattern CCCD_PATTERN = Pattern.compile("^\\d{12}$");
    private static final Pattern APT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9-]+$");
    private static final Pattern RELATION_PATTERN = Pattern.compile("^[\\p{L}\\s/()\\-]+$");

    private InputValidator() {}

    public static String validateApartmentCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException("Nhập số căn hộ.");
        }
        String trimmed = code.trim();
        if (trimmed.length() > 20 || !APT_CODE_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException("Số căn hộ chỉ gồm chữ, số hoặc dấu '-' (tối đa 20 ký tự).");
        }
        return trimmed;
    }

    public static String validateFullName(String name, String fieldLabel) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Nhập " + fieldLabel + ".");
        }
        String normalized = name.trim().replaceAll("\\s+", " ");
        if (normalized.length() > 100) {
            throw new BusinessException(capitalize(fieldLabel) + " không được vượt quá 100 ký tự.");
        }
        if (!NAME_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(capitalize(fieldLabel) + " không được chứa số hoặc ký tự đặc biệt.");
        }
        return normalized;
    }

    public static String validatePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }
        String trimmed = phone.trim();
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException("Số điện thoại không hợp lệ (phải gồm đúng 10 chữ số và bắt đầu bằng số 0).");
        }
        return trimmed;
    }

    /**
     * Kiểm tra số CCCD Việt Nam:
     * - Đúng 12 chữ số (không chấp nhận chữ cái hay ký tự đặc biệt).
     * - 3 chữ số đầu là mã tỉnh/thành phố hợp lệ (001 đến 096).
     * - Chữ số thứ 4 là mã thế kỷ & giới tính (0-9).
     */
    public static String validateIdNumber(String idNumber) {
        if (idNumber == null || idNumber.isBlank()) {
            return null;
        }
        String trimmed = idNumber.trim();
        if (!CCCD_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException("Số CCCD phải gồm đúng 12 chữ số và không chứa ký tự chữ hoặc ký tự đặc biệt.");
        }
        int provinceCode = Integer.parseInt(trimmed.substring(0, 3));
        if (provinceCode < 1 || provinceCode > 96) {
            throw new BusinessException("Số CCCD không đúng quy tắc (3 chữ số đầu mã tỉnh phải từ 001 đến 096).");
        }
        return trimmed;
    }

    public static String validateRelation(String relation) {
        if (relation == null || relation.isBlank()) {
            return "";
        }
        String trimmed = relation.trim().replaceAll("\\s+", " ");
        if (trimmed.length() > 50) {
            throw new BusinessException("Quan hệ với chủ hộ không được vượt quá 50 ký tự.");
        }
        if (!RELATION_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException("Quan hệ với chủ hộ không được chứa chữ số hoặc ký tự đặc biệt.");
        }
        return trimmed;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
