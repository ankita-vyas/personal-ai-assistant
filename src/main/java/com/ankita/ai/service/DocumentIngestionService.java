package com.ankita.ai.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

@Service
public class DocumentIngestionService {

    private final DocumentParser documentParser;
    private final EmbeddingStoreIngestor ingestor;
    private final DocumentClassificationService classificationService;

    public DocumentIngestionService(
            DocumentParser documentParser,
            EmbeddingStoreIngestor ingestor,
            DocumentClassificationService classificationService) {

        this.documentParser = documentParser;
        this.ingestor = ingestor;
        this.classificationService = classificationService;
    }

    public UploadResult ingest(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a file.");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null ||
                !fileName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException(
                    "Only PDF files are supported.");
        }

        byte[] fileBytes = file.getBytes();

        // STEP 1: Extract PDF content
        Document document = documentParser.parse(
                new ByteArrayInputStream(fileBytes));

        // STEP 2: Generate document ID
        String documentId = UUID.randomUUID().toString();

        // STEP 3: Understand the uploaded document
        DocumentClassificationService.DocumentClassification
                classification =
                classificationService.classify(document.text());

        // STEP 4: Attach metadata before ingestion
        document.metadata().put("documentId", documentId);
        document.metadata().put("fileName", fileName);
        document.metadata().put(
                "documentType", classification.documentType());

        // STEP 5: Split, embed and store in Qdrant
        ingestor.ingest(document);

        return new UploadResult(
                documentId,
                fileName,
                classification.documentType(),
                document.text().length(),
                "Document successfully indexed"
        );
    }

    public record UploadResult(
            String documentId,
            String fileName,
            String documentType,
            int extractedCharacters,
            String message
    ) {
    }
}
