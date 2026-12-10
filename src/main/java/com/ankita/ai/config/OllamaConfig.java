
package com.ankita.ai.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Duration;

@Configuration
public class OllamaConfig {

    @Value("${app.ollama.base-url}")
    private String baseUrl;

    @Value("${app.ollama.chat-model}")
    private String modelName;

    @Value("${app.ollama.temperature}")
    private double temperature;

    @Value("${app.ollama.timeout}")
    private long timeout;

    @Value("${app.ollama.embedding-model}")
    private String embeddingModelName;


    // Normal ChatModel for RAG answer generation
    // and other existing services
    @Bean
    @Primary
    public ChatModel chatModel() {

        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(timeout))
                .numPredict(1200)
                .think(false)
                .build();
    }


    // Separate ChatModel for query understanding.
    // JSON response format helps produce machine-readable output.
    @Bean
    public ChatModel queryUnderstandingChatModel() {

        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.0)
                .timeout(Duration.ofSeconds(timeout))
                .think(false)
                .responseFormat(ResponseFormat.JSON)
                .build();
    }


    @Bean
    public EmbeddingModel embeddingModel() {

        return OllamaEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .modelName(embeddingModelName)
                .build();
    }
}
