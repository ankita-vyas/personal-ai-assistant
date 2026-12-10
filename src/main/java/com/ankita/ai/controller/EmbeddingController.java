package com.ankita.ai.controller;

import com.ankita.ai.service.EmbeddingService;
import dev.langchain4j.data.embedding.Embedding;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    public EmbeddingController(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @PostMapping
    public EmbeddingResponse generate(@RequestBody EmbeddingRequest request) {

        Embedding embedding =
                embeddingService.generateEmbedding(request.text());

        float[] vector = embedding.vector();

        return new EmbeddingResponse(
                request.text(),
                vector.length,
                Arrays.copyOf(vector, Math.min(10, vector.length))
        );
    }

    public record EmbeddingRequest(String text) {}

    public record EmbeddingResponse(
            String originalText,
            int dimensions,
            float[] firstTenVectorValues
    ) {}
}