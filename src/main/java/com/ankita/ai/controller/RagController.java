package com.ankita.ai.controller;

import com.ankita.ai.dto.RagRequest;
import com.ankita.ai.service.RagService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ask")
    public RagService.RagResponse ask(
            @RequestBody RagRequest request) {

        return ragService.askQuestion(
                request.question()
        );
    }
}