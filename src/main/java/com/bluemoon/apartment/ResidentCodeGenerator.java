package com.bluemoon.apartment;

import java.security.SecureRandom;

/**
 * Sinh mã cư dân ngẫu nhiên, duy nhất, độ dài 6 ký tự thuộc tập [a-zA-Z0-9].
 */
public final class ResidentCodeGenerator {
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    public static final int CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ResidentCodeGenerator() {}

    public static String generate() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    public static String generateUnique(ResidentRepository repository) {
        for (int attempt = 0; attempt < 30; attempt++) {
            String code = generate();
            if (repository == null || !repository.existsByResidentCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Không thể sinh mã cư dân duy nhất, vui lòng thử lại.");
    }
}
