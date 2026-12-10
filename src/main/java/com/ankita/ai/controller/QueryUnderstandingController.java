package com.ankita.ai.controller;

import com.ankita.ai.dto.QueryAnalysis;
import com.ankita.ai.service.QueryUnderstandingService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/query")
public class QueryUnderstandingController {

    private final QueryUnderstandingService service;

    public QueryUnderstandingController(
            QueryUnderstandingService service) {
        this.service = service;
    }

    @PostMapping("/understand")
    public QueryAnalysis understand(
            @RequestBody QueryRequest request) {

        return service.understand(request.question());
    }

    public record QueryRequest(String question) {
    }
}
