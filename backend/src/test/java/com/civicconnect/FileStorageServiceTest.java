package com.civicconnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.civicconnect.config.StorageProperties;
import com.civicconnect.entity.ComplaintImage;
import com.civicconnect.exception.BadRequestException;
import com.civicconnect.exception.ResourceNotFoundException;
import com.civicconnect.service.FileStorageService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FileStorageServiceTest {

    // Minimal valid 1x1 PNG bytes
    private static final byte[] VALID_PNG = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    private static final byte[] VALID_JPEG = new byte[] {
        (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F'
    };

    @TempDir
    Path tempDir;

    @Test
    void storesAndLoadsValidImagesWithUuidNames() {
        FileStorageService service = new FileStorageService(new StorageProperties(tempDir.toString(), 4, 1024 * 1024));
        MockMultipartFile png = new MockMultipartFile("images", "../../evil.png", "image/png", VALID_PNG);
        MockMultipartFile jpg = new MockMultipartFile("images", "pothole.jpg", "image/jpeg", VALID_JPEG);

        List<ComplaintImage> stored = service.storeImages(List.of(png, jpg));

        assertThat(stored).hasSize(2);
        assertThat(stored.get(0).getStoredFilename()).endsWith(".png");
        assertThat(stored.get(0).getOriginalFilename()).isEqualTo("evil.png");
        assertThat(stored.get(1).getStoredFilename()).endsWith(".jpg");

        var resource = service.loadAsResource(stored.get(0).getStoredFilename());
        assertThat(resource.contentType()).isEqualTo("image/png");
        assertThat(resource.resource().exists()).isTrue();
    }

    @Test
    void rejectsSpoofedContentAndPathTraversal() {
        FileStorageService service = new FileStorageService(new StorageProperties(tempDir.toString(), 4, 1024 * 1024));
        MockMultipartFile fakePng = new MockMultipartFile("images", "shell.png", "image/png", "not-a-png".getBytes());

        assertThatThrownBy(() -> service.storeImages(List.of(fakePng)))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("does not match");

        assertThatThrownBy(() -> service.loadAsResource("../application.yml"))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectsTooManyFiles() {
        FileStorageService service = new FileStorageService(new StorageProperties(tempDir.toString(), 2, 1024 * 1024));
        MockMultipartFile f1 = new MockMultipartFile("images", "1.png", "image/png", VALID_PNG);
        MockMultipartFile f2 = new MockMultipartFile("images", "2.png", "image/png", VALID_PNG);
        MockMultipartFile f3 = new MockMultipartFile("images", "3.png", "image/png", VALID_PNG);

        assertThatThrownBy(() -> service.storeImages(List.of(f1, f2, f3)))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("at most 2");
    }
}
