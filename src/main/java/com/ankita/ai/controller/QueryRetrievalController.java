
package com.ankita.ai.controller;

import com.ankita.ai.dto.QueryRetrievalResponse;
import com.ankita.ai.service.QueryUnderstandingService;
import com.ankita.ai.service.DocumentSearchService;
import com.ankita.ai.service.RagAnswerService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rag")
public class QueryRetrievalController {

    private final QueryUnderstandingService queryUnderstandingService;
    private final DocumentSearchService documentSearchService;
    private final RagAnswerService ragAnswerService;

    public QueryRetrievalController(
            QueryUnderstandingService queryUnderstandingService,
            DocumentSearchService documentSearchService,
            RagAnswerService ragAnswerService) {

        this.queryUnderstandingService = queryUnderstandingService;
        this.documentSearchService = documentSearchService;
        this.ragAnswerService = ragAnswerService;
    }

    @PostMapping("/ask")
    public QueryRetrievalResponse ask(@RequestBody Map<String, String> request) {

        String question = request.get("question");

        var analysis = queryUnderstandingService.understand(question);

        List<String> chunks = documentSearchService.search(
                analysis.documentTypes(),
                analysis.rewrittenQuery()
        );

        String answer = ragAnswerService.generateAnswer(
                question,
                chunks
        );

        return new QueryRetrievalResponse(
                question,
                analysis,
                chunks,
                answer
        );

    }
}
