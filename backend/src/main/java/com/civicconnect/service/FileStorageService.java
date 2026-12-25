package com.civicconnect.service;

import com.civicconnect.config.StorageProperties;
import com.civicconnect.entity.ComplaintImage;
import com.civicconnect.exception.BadRequestException;
import com.civicconnect.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private static final Pattern SAFE_FILENAME_PATTERN =
        Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)$");

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
        "image/jpeg", "jpg",
        "image/png", "png",
        "image/webp", "webp"
    );

    private static final Map<String, String> EXTENSION_TO_CONTENT_TYPE = Map.of(
        "jpg", "image/jpeg",
        "png", "image/png",
        "webp", "image/webp"
    );

    private final Path uploadRoot;
    private final int maxFilesPerComplaint;
    private final long maxFileSizeBytes;

    public FileStorageService(StorageProperties properties) {
        this.uploadRoot = Paths.get(properties.uploadDir()).toAbsolutePath().normalize();
        this.maxFilesPerComplaint = properties.maxFilesPerComplaint();
        this.maxFileSizeBytes = properties.maxFileSizeBytes();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory: " + this.uploadRoot, ex);
        }
    }

    public List<ComplaintImage> storeImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = files.stream()
            .filter(f -> f != null && !f.isEmpty())
            .toList();
        if (nonEmpty.isEmpty()) {
            return List.of();
        }
        if (nonEmpty.size() > maxFilesPerComplaint) {
            throw new BadRequestException("You can upload at most " + maxFilesPerComplaint + " images per complaint");
        }

        List<ComplaintImage> stored = new ArrayList<>(nonEmpty.size());
        try {
            for (MultipartFile file : nonEmpty) {
                stored.add(storeSingleImage(file));
            }
            return stored;
        } catch (RuntimeException ex) {
            deleteQuietly(stored.stream().map(ComplaintImage::getStoredFilename).toList());
            throw ex;
        }
    }

    private ComplaintImage storeSingleImage(MultipartFile file) {
        if (file.getSize() <= 0) {
            throw new BadRequestException("Uploaded image file is empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException(
                "Each image must not exceed " + (maxFileSizeBytes / (1024 * 1024)) + " MB"
            );
        }

        String declaredType = file.getContentType();
        if (declaredType == null || !ALLOWED_CONTENT_TYPES.containsKey(declaredType.toLowerCase())) {
            throw new BadRequestException("Only JPEG, PNG, and WebP images are allowed");
        }

        String detectedType = detectImageMimeType(file);
        if (detectedType == null || !detectedType.equals(declaredType.toLowerCase())) {
            throw new BadRequestException("Uploaded file content does not match a valid JPEG, PNG, or WebP image");
        }

        String ext = ALLOWED_CONTENT_TYPES.get(detectedType);
        String storedFilename = UUID.randomUUID() + "." + ext;
        Path target = resolveSafePath(storedFilename);

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.error("Failed to store uploaded file {}", storedFilename, ex);
            throw new IllegalStateException("Could not store uploaded image", ex);
        }

        String sanitizedOriginal = sanitizeOriginalFilename(file.getOriginalFilename(), storedFilename);
        return new ComplaintImage(storedFilename, sanitizedOriginal, detectedType, file.getSize());
    }

    public StoredFileResource loadAsResource(String filename) {
        if (filename == null || !SAFE_FILENAME_PATTERN.matcher(filename).matches()) {
            throw new ResourceNotFoundException("File not found");
        }
        Path filePath = resolveSafePath(filename);
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("File not found");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not found");
            }
            String ext = filename.substring(filename.lastIndexOf('.') + 1);
            String contentType = EXTENSION_TO_CONTENT_TYPE.getOrDefault(ext, "application/octet-stream");
            return new StoredFileResource(resource, contentType);
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("File not found");
        }
    }

    public void deleteQuietly(List<String> storedFilenames) {
        for (String name : storedFilenames) {
            if (name == null || !SAFE_FILENAME_PATTERN.matcher(name).matches()) {
                continue;
            }
            try {
                Files.deleteIfExists(resolveSafePath(name));
            } catch (IOException ex) {
                log.warn("Failed to remove orphan upload {}", name, ex);
            }
        }
    }

    private Path resolveSafePath(String filename) {
        Path resolved = uploadRoot.resolve(filename).normalize();
        if (!resolved.startsWith(uploadRoot) || !resolved.getParent().equals(uploadRoot)) {
            throw new BadRequestException("Invalid file path");
        }
        return resolved;
    }

    private String detectImageMimeType(MultipartFile file) {
        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream in = file.getInputStream()) {
            bytesRead = in.readNBytes(header, 0, header.length);
        } catch (IOException ex) {
            return null;
        }
        if (bytesRead >= 3
            && (header[0] & 0xFF) == 0xFF
            && (header[1] & 0xFF) == 0xD8
            && (header[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytesRead >= 8
            && (header[0] & 0xFF) == 0x89
            && header[1] == 0x50
            && header[2] == 0x4E
            && header[3] == 0x47
            && header[4] == 0x0D
            && header[5] == 0x0A
            && header[6] == 0x1A
            && header[7] == 0x0A) {
            return "image/png";
        }
        if (bytesRead >= 12
            && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
            && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private String sanitizeOriginalFilename(String original, String fallback) {
        if (original == null || original.isBlank()) {
            return fallback;
        }
        String base = original.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        String cleaned = base.replaceAll("[\\r\\n\\t\\p{Cntrl}]", "_").trim();
        if (cleaned.isEmpty()) {
            return fallback;
        }
        return cleaned.length() > 255 ? cleaned.substring(cleaned.length() - 255) : cleaned;
    }

    public record StoredFileResource(Resource resource, String contentType) {
    }
}
