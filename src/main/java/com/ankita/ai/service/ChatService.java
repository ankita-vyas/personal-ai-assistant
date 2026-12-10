package com.ankita.ai.service;

import com.ankita.ai.dto.ChatReply;
import dev.langchain4j.model.chat.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final ChatModel chatModel;
    private final String modelName;

    public ChatService(
            ChatModel chatModel,
            @Value("${app.ollama.chat-model}") String modelName) {
        this.chatModel = chatModel;
        this.modelName = modelName;
    }

    public ChatReply askQuestion(String question) {
        // Send the user's question to the local Ollama chat model.
        String answer = chatModel.chat(question);

        // Return the original question, generated answer and model name.
        return new ChatReply(question, answer, modelName);
    }
}
