package com.ankita.ai.controller;


import com.ankita.ai.dto.DocumentSearchRequest;
import com.ankita.ai.service.DocumentSearchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentSearchController {

    private final DocumentSearchService searchService;

    public DocumentSearchController(
            DocumentSearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/{documentId}/search")
    public List<String> search(
            @PathVariable String documentId,
            @RequestBody DocumentSearchRequest request) {

        return searchService.search(
                documentId,
                request.question()
        );
    }
}