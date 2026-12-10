package com.ankita.ai.dto;



import java.util.List;

public record RetrievalPlan(
        String intent,
        List<String> documentTypes,
        String rewrittenQuery,
        String scope
) {
}
