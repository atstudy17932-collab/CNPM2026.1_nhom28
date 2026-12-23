package com.bluemoon.apartment;

import com.bluemoon.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AvatarStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void store_acceptsMultipleImageFormatsAndResolvesFile() {
        AvatarStorage storage = new AvatarStorage(tempDir);

        MockMultipartFile png = new MockMultipartFile("avatar", "photo.png", "image/png", new byte[]{1, 2, 3});
        MockMultipartFile webp = new MockMultipartFile("avatar", "photo.webp", "image/webp", new byte[]{4, 5, 6});
        MockMultipartFile svg = new MockMultipartFile("avatar", "icon.svg", "image/svg+xml", "<svg/>".getBytes());

        String url1 = storage.store(png);
        String url2 = storage.store(webp);
        String url3 = storage.store(svg);

        assertTrue(url1.startsWith("/apartments/avatars/") && url1.endsWith(".png"));
        assertTrue(url2.endsWith(".webp"));
        assertTrue(url3.endsWith(".svg"));

        String filename = url1.substring("/apartments/avatars/".length());
        assertNotNull(storage.resolve(filename));
        assertEquals("image/png", storage.contentTypeFor(filename));
    }

    @Test
    void store_rejectsNonImageOrPathTraversal() {
        AvatarStorage storage = new AvatarStorage(tempDir);

        MockMultipartFile pdf = new MockMultipartFile("avatar", "doc.pdf", "application/pdf", new byte[]{1, 2});
        assertThrows(BusinessException.class, () -> storage.store(pdf));

        assertNull(storage.resolve("../secret.txt"));
        assertNull(storage.store(null));
    }
}
