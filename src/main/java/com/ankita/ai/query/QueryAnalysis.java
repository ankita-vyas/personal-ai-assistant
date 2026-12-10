package com.ankita.ai.query;

import java.util.List;

public record QueryAnalysis(
        String intent,
        RetrievalScope retrievalScope,
        List<String> documentTypes,
        List<String> entities,
        String rewrittenQuery,
        double confidence
) {
}