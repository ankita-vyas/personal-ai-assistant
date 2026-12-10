package com.ankita.ai.dto;



public record DocumentUploadResponse(
        String documentId,
        String fileName,
        String documentType,
        int extractedCharacters,
        String message
) {
}