
package com.ankita.ai.service;

import dev.langchain4j.model.chat.ChatModel;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class DocumentClassificationService {

    private final ChatModel chatModel;
    private final DocumentTypeDetector detector;

    public DocumentClassificationService(
            ChatModel chatModel,
            DocumentTypeDetector detector) {
        this.chatModel = chatModel;
        this.detector = detector;
    }
    private static final List<String> ALLOWED_TYPES = List.of(
            "PAYSLIP",
            "BANK_STATEMENT",
            "PROPERTY_COST_SHEET",
            "INSURANCE_POLICY",
            "TAX_DOCUMENT",
            "EDUCATION_CERTIFICATE",
            "OTHER"
    );




    public DocumentClassification classify(String documentText) {

        // Step 1: Try strong document identifiers.
        String detectedType = detector.detect(documentText);

        if (detectedType != null) {
            return new DocumentClassification(detectedType);
        }

        // Step 2: Use LLM if document is ambiguous.
        String sample = documentText.substring(
                0, Math.min(documentText.length(), 4000));

        String prompt = """
        Classify this document into exactly one category.
        Return only the category name.

        Categories:
        PAYSLIP
        BANK_STATEMENT
        PROPERTY_COST_SHEET
        INSURANCE_POLICY
        TAX_DOCUMENT
        EDUCATION_CERTIFICATE
        OTHER

        Document:
        %s
        """.formatted(sample);

        String response = chatModel.chat(prompt);

        String documentType = normalize(response);

        return new DocumentClassification(documentType);
    }


    private String normalize(String response) {

        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "Empty classification response");
        }

        String cleaned = response
                .replaceAll("<think>[\\s\\S]*?</think>", "")
                .toUpperCase(Locale.ROOT);

        // Prefer an exact category on its own line.
        for (String type : ALLOWED_TYPES) {

            boolean found = cleaned.lines()
                    .map(String::trim)
                    .anyMatch(line ->
                            line.equals(type) ||
                                    line.equals("- " + type) ||
                                    line.equals("* " + type));

            if (found) {
                return type;
            }
        }

        throw new IllegalStateException(
                "No valid category found in LLM response: " + response);
    }


    public record DocumentClassification(String documentType) {
    }
}
