package com.ankita.ai.controller;

import dev.langchain4j.model.chat.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/model-test")
public class ModelTestController {

    private final ChatModel chatModel;

    public ModelTestController(
            @Qualifier("chatModel") ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping
    public String test() {
        return chatModel.chat("Reply with exactly: HELLO");
    }
}