package com.ankita.ai.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ContextAggregator {

    public String aggregate(List<String> chunks) {

        if (chunks == null || chunks.isEmpty()) {
            return "No relevant document content was found.";
        }

        return chunks.stream()
                .filter(chunk -> chunk != null && !chunk.isBlank())
                .distinct()
                .collect(Collectors.joining("\n\n--- DOCUMENT CHUNK ---\n\n"));
    }
}
