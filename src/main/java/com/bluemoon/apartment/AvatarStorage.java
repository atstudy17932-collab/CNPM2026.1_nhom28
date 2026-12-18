package com.bluemoon.apartment;

import com.bluemoon.common.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lưu trữ ảnh đại diện cho Căn hộ & Nhân khẩu (hỗ trợ nhiều định dạng ảnh phổ biến).
 */
@Component
public class AvatarStorage {
    public static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_EXTS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".svg", ".jfif", ".avif"
    );
    private static final Map<String, String> MIME_BY_EXT = Map.of(
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".jfif", "image/jpeg",
            ".png", "image/png",
            ".gif", "image/gif",
            ".webp", "image/webp",
            ".bmp", "image/bmp",
            ".svg", "image/svg+xml",
            ".avif", "image/avif"
    );

    private final Path uploadDir;

    public AvatarStorage() {
        this(Paths.get("uploads", "avatars"));
    }

    public AvatarStorage(Path uploadDir) {
        this.uploadDir = uploadDir.toAbsolutePath().normalize();
    }

    /**
     * Kiểm tra và lưu ảnh đại diện. Trả về URL hiển thị (/apartments/avatars/<filename>) hoặc null nếu không chọn file.
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Ảnh đại diện không được vượt quá 5MB.");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().trim();
        String ext = extractExt(original);
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTS.contains(ext) || (!contentType.isEmpty() && !contentType.startsWith("image/"))) {
            throw new BusinessException("Định dạng ảnh không hợp lệ (hỗ trợ JPG, JPEG, PNG, GIF, WEBP, BMP, SVG, AVIF).");
        }
        try {
            Files.createDirectories(uploadDir);
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;
            Path target = uploadDir.resolve(filename).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new BusinessException("Tên tệp ảnh không hợp lệ.");
            }
            file.transferTo(target);
            return "/apartments/avatars/" + filename;
        } catch (IOException e) {
            throw new BusinessException("Không thể lưu ảnh đại diện: " + e.getMessage());
        }
    }

    public Path resolve(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return null;
        }
        Path p = uploadDir.resolve(filename).normalize();
        if (!p.startsWith(uploadDir) || !Files.exists(p)) {
            return null;
        }
        return p;
    }

    public String contentTypeFor(String filename) {
        String ext = extractExt(filename);
        return MIME_BY_EXT.getOrDefault(ext, "application/octet-stream");
    }

    private static String extractExt(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }
}
