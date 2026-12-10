package com.ankita.ai.controller;

import com.ankita.ai.dto.ChatReply;
import com.ankita.ai.dto.ChatRequest;
import com.ankita.ai.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatReply chat(@Valid @RequestBody ChatRequest request) {
        return chatService.askQuestion(request.question());
    }
}
