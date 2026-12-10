package com.ankita.ai.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VectorService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    public VectorService(
            EmbeddingModel embeddingModel,
            EmbeddingStore<TextSegment> embeddingStore) {

        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
    }

    // Generate embedding and save it in Qdrant
    public String saveText(String text) {

        // Step 1: Convert original text into a vector
        Embedding embedding =
                embeddingModel.embed(text).content();

        // Step 2: Keep the original text with its vector
        TextSegment segment = TextSegment.from(text);

        // Step 3: Store both in Qdrant
        return embeddingStore.add(embedding, segment);
    }

    // Search for semantically similar text
    public List<SearchResult> search(String question) {

        // Step 1: Convert question into a vector
        Embedding queryEmbedding =
                embeddingModel.embed(question).content();

        // Step 2: Search Qdrant for similar vectors
        EmbeddingSearchRequest request =
                EmbeddingSearchRequest.builder()
                        .queryEmbedding(queryEmbedding)
                        .maxResults(3)
                        .build();

        // Step 3: Retrieve matching text
        List<EmbeddingMatch<TextSegment>> matches =
                embeddingStore.search(request).matches();

        // Step 4: Return text and similarity score
        return matches.stream()
                .map(match -> new SearchResult(
                        match.embedded().text(),
                        match.score()
                ))
                .toList();
    }

    public record SearchResult(
            String text,
            double score
    ) {}
}