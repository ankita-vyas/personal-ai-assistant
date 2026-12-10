package com.ankita.ai.config;


import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagIngestionConfig {

    // LangChain4j's PDF parser
    @Bean
    public DocumentParser documentParser() {
        return new ApachePdfBoxDocumentParser();
    }

    // LangChain4j's complete ingestion pipeline
    @Bean
    public EmbeddingStoreIngestor embeddingStoreIngestor(
            EmbeddingModel embeddingModel,
            EmbeddingStore<TextSegment> embeddingStore) {

        return EmbeddingStoreIngestor.builder()

                // Split large documents into smaller segments
                .documentSplitter(DocumentSplitters.recursive(1000, 200))

                // Your existing BGE-M3 embedding model
                .embeddingModel(embeddingModel)

                // Your existing Qdrant vector store
                .embeddingStore(embeddingStore)

                .build();
    }
}