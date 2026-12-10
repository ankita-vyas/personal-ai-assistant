package com.ankita.ai.controller;

import com.ankita.ai.dto.DocumentUploadResponse;
import com.ankita.ai.service.DocumentIngestionService;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentIngestionService ingestionService;

    public DocumentController(
            DocumentIngestionService ingestionService) {

        this.ingestionService = ingestionService;
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public DocumentUploadResponse upload(
            @RequestParam("file") MultipartFile file)
            throws IOException {

        var result = ingestionService.ingest(file);

        return new DocumentUploadResponse(
                result.documentId(),
                result.fileName(),
                result.documentType(),
                result.extractedCharacters(),
                result.message()
        );
    }
}
