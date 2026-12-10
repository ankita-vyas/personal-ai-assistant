package com.ankita.ai.dto;

import java.util.List;

public record QueryAnalysis(
        String intent,
        List<String> documentTypes,
        String rewrittenQuery,
        String scope
) {
}
