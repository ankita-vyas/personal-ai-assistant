package com.ankita.ai.controller;

import com.ankita.ai.service.VectorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vectors")
public class VectorController {

    private final VectorService vectorService;

    public VectorController(VectorService vectorService) {
        this.vectorService = vectorService;
    }

    // Save text and its embedding
    @PostMapping("/save")
    public SaveResponse save(@RequestBody SaveRequest request) {

        String id = vectorService.saveText(request.text());

        return new SaveResponse(
                id,
                "Text successfully stored in Qdrant"
        );
    }

    // Search for similar text
    @PostMapping("/search")
    public List<VectorService.SearchResult> search(
            @RequestBody SearchRequest request) {

        return vectorService.search(request.question());
    }

    public record SaveRequest(String text) {}

    public record SearchRequest(String question) {}

    public record SaveResponse(String id, String message) {}
}
