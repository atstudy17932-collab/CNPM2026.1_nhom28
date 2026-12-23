package com.bluemoon.apartment;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.nio.file.Path;

/** Phục vụ ảnh đại diện đã tải lên cho Căn hộ và Nhân khẩu. */
@Controller
@RequestMapping("/apartments/avatars")
@RequiredArgsConstructor
public class AvatarController {
    private final AvatarStorage storage;

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serve(@PathVariable String filename) {
        Path file = storage.resolve(filename);
        if (file == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storage.contentTypeFor(filename)))
                .body(new FileSystemResource(file));
    }
}
