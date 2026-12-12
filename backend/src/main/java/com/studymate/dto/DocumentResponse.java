package com.studymate.dto;

import java.time.Instant;

import com.studymate.model.StudyDocument;

public record DocumentResponse(
        String id,
        String filename,
        long sizeBytes,
        int pageCount,
        int chunkCount,
        String status,
        String errorMessage,
        Instant uploadedAt) {

    public static DocumentResponse from(StudyDocument document) {
        return new DocumentResponse(
                document.getId(),
                document.getFilename(),
                document.getSizeBytes(),
                document.getPageCount(),
                document.getChunkCount(),
                document.getStatus().name(),
                document.getErrorMessage(),
                document.getUploadedAt());
    }
}
