
package com.ankita.ai.service;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

@Service
public class DocumentSearchService {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;

    public DocumentSearchService(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
    }

    // Existing search by document ID

    // Existing method: search using a specific document ID
    public List<String> search(String documentId, String question) {

        EmbeddingStoreContentRetriever retriever =
                EmbeddingStoreContentRetriever.builder()
                        .embeddingStore(embeddingStore)
                        .embeddingModel(embeddingModel)
                        .maxResults(5)
                        .minScore(0.50)
                        .filter(metadataKey("documentId")
                                .isEqualTo(documentId))
                        .build();

        List<Content> results = retriever.retrieve(Query.from(question));

        return results.stream()
                .map(content -> content.textSegment().text())
                .toList();
    }


    // New method: search using multiple document types
    public List<String> search(List<String> documentTypes, String question) {

        List<String> allResults = new ArrayList<>();

        for (String documentType : documentTypes) {

            EmbeddingStoreContentRetriever retriever =
                    EmbeddingStoreContentRetriever.builder()
                            .embeddingStore(embeddingStore)
                            .embeddingModel(embeddingModel)
                            .maxResults(5)
                            .minScore(0.50)
                            .filter(metadataKey("documentType")
                                    .isEqualTo(documentType))
                            .build();

            List<Content> results = retriever.retrieve(Query.from(question));

            results.stream()
                    .map(content -> content.textSegment().text())
                    .forEach(allResults::add);
        }

        return allResults.stream()
                .distinct()
                .toList();
    }


    // New search by document types
    public List<String> searchByDocumentTypes(
            List<String> documentTypes,
            String question,
            String scope) {

        Set<String> uniqueChunks = new LinkedHashSet<>();

        if ("ALL".equals(scope)) {

            // Search across all indexed documents.
            EmbeddingStoreContentRetriever retriever =
                    EmbeddingStoreContentRetriever.builder()
                            .embeddingStore(embeddingStore)
                            .embeddingModel(embeddingModel)
                            .maxResults(10)
                            .minScore(0.50)
                            .build();

            List<Content> results = retriever.retrieve(
                    Query.from(question));

            results.stream()
                    .map(content -> content.textSegment().text())
                    .forEach(uniqueChunks::add);

        } else {

            // Search each selected document type separately.
            for (String documentType : documentTypes) {

                EmbeddingStoreContentRetriever retriever =
                        EmbeddingStoreContentRetriever.builder()
                                .embeddingStore(embeddingStore)
                                .embeddingModel(embeddingModel)
                                .maxResults(5)
                                .minScore(0.50)
                                .filter(metadataKey("documentType")
                                        .isEqualTo(documentType))
                                .build();

                List<Content> results = retriever.retrieve(
                        Query.from(question));

                results.stream()
                        .map(content -> content.textSegment().text())
                        .forEach(uniqueChunks::add);
            }
        }

        return new ArrayList<>(uniqueChunks);
    }
}
