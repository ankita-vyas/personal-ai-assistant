
package com.ankita.ai.service;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RagAnswerService {

    private final ChatModel chatModel;
    private final ContextAggregator contextAggregator;

    public RagAnswerService(
            @Qualifier("chatModel") ChatModel chatModel,
            ContextAggregator contextAggregator) {

        this.chatModel = chatModel;
        this.contextAggregator = contextAggregator;
    }

    public String generateAnswer(
            String question,
            List<String> retrievedChunks) {

        if (retrievedChunks == null || retrievedChunks.isEmpty()) {
            return "I could not find relevant information in your documents.";
        }

        String context = contextAggregator.aggregate(retrievedChunks);

        String systemPrompt = """
                You are a personal document assistant.

                Answer the user's question using ONLY the supplied
                document context.

                STRICT RULES:
                1. Return only the final answer.
                2. Never narrate your analysis or reasoning.
                3. Never start with phrases like "We are given a question".
                4. Never invent financial information.
                5. Mention the document dates.
                6. Clearly distinguish monthly salary from annual salary.
                7. Distinguish consideration value, agreement value,
                   and total unit cost.
                8. Use tables for financial comparisons.
                9. If information is unavailable, say so.
                10. Do not confuse payment schedule amounts with
                    total property cost.
                11. Finish with a short conclusion.
                """;

        String userPrompt = """
        /no_think

        DOCUMENT CONTEXT:
        %s

        USER QUESTION:
        %s

        Return only the final answer.
        Do not explain your reasoning.
        Keep the answer concise and complete.
        """.formatted(context, question);

        ChatRequest request = ChatRequest.builder()
                .messages(
                        SystemMessage.from(systemPrompt),
                        UserMessage.from(userPrompt)
                )
                .build();

        ChatResponse response = chatModel.chat(request);

        String answer = response.aiMessage().text();
        answer = extractFinalAnswer(answer);
        if (answer == null || answer.isBlank()) {
            throw new IllegalStateException(
                    "ChatModel returned an empty answer."
            );
        }

        return answer.trim();
    }
    private String extractFinalAnswer(String answer) {

        if (answer == null || answer.isBlank()) {
            return answer;
        }

        String closingTag = "</think>";

        int thinkingEnd = answer.lastIndexOf(closingTag);

        if (thinkingEnd != -1) {
            return answer.substring(
                    thinkingEnd + closingTag.length()
            ).trim();
        }

        return answer.trim();
    }
}
