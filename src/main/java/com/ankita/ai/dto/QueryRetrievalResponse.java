package com.ankita.ai.dto;

import java.util.List;

public record QueryRetrievalResponse(
        String question,
        QueryAnalysis analysis,
        List<String> retrievedChunks,
        String answer
) {}