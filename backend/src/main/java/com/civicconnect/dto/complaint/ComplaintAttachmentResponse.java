package com.civicconnect.dto.complaint;

import com.civicconnect.entity.ComplaintImage;

public record ComplaintAttachmentResponse(
    String filename,
    String originalFilename,
    String contentType,
    long sizeBytes,
    String url
) {
    public static ComplaintAttachmentResponse from(ComplaintImage image) {
        return new ComplaintAttachmentResponse(
            image.getStoredFilename(),
            image.getOriginalFilename(),
            image.getContentType(),
            image.getFileSize(),
            "/api/uploads/" + image.getStoredFilename()
        );
    }
}
