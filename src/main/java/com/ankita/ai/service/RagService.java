package com.ankita.ai.service;


import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.store.embedding.EmbeddingStore;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RagService {
  /*  Question
   |
    v
            EmbeddingStoreContentRetriever
   |
    v
            Qdrant
   |
    v
            Qwen3
   |
    v
            Answer*/
    private final ChatModel chatModel;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    public RagService(
            ChatModel chatModel,
            EmbeddingModel embeddingModel,
            EmbeddingStore<TextSegment> embeddingStore) {

        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
    }

    public RagResponse askQuestion(String question) {

        // Search across the entire collection
        EmbeddingStoreContentRetriever retriever =
                EmbeddingStoreContentRetriever.builder()

                        .embeddingStore(embeddingStore)
                        .embeddingModel(embeddingModel)

                        .maxResults(10)
                        .minScore(0.50)

                        .build();

        // Create the AI assistant
        DocumentAssistant assistant =
                AiServices.builder(DocumentAssistant.class)

                        .chatModel(chatModel)

                        .contentRetriever(retriever)

                        .build();

        // Ask the question
        Result<String> result = assistant.chat(question);

        // Collect retrieved source chunks
        List<String> sources = result.sources()
                .stream()
                .map(content -> content.textSegment().text())
                .toList();

        return new RagResponse(
                result.content(),
                sources
        );
    }

    public record RagResponse(
            String answer,
            List<String> sources
    ) {}
}