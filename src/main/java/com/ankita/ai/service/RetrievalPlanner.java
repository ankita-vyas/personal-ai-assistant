package com.ankita.ai.service;

import com.ankita.ai.dto.QueryAnalysis;
import com.ankita.ai.dto.RetrievalPlan;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class RetrievalPlanner {

    private static final List<String> ALLOWED_TYPES = List.of(
            "PAYSLIP",
            "BANK_STATEMENT",
            "PROPERTY_COST_SHEET",
            "INSURANCE_POLICY",
            "TAX_DOCUMENT",
            "EDUCATION_CERTIFICATE",
            "OTHER"
    );

    private static final List<String> ALLOWED_INTENTS = List.of(
            "FACT_LOOKUP",
            "SUMMARY",
            "COMPARISON",
            "ANALYSIS"
    );

    public RetrievalPlan createPlan(QueryAnalysis analysis) {

        if (analysis == null) {
            throw new IllegalArgumentException(
                    "Query analysis cannot be null");
        }

        String intent = analysis.intent()
                .toUpperCase(Locale.ROOT);

        String scope = analysis.scope()
                .toUpperCase(Locale.ROOT);

        if (!ALLOWED_INTENTS.contains(intent)) {
            throw new IllegalArgumentException(
                    "Unsupported intent: " + intent);
        }

        if (!List.of("SELECTED", "ALL").contains(scope)) {
            throw new IllegalArgumentException(
                    "Unsupported scope: " + scope);
        }

        List<String> documentTypes = analysis.documentTypes()
                .stream()
                .map(type -> type.toUpperCase(Locale.ROOT))
                .distinct()
                .toList();

        if (documentTypes.stream()
                .anyMatch(type -> !ALLOWED_TYPES.contains(type))) {
            throw new IllegalArgumentException(
                    "Unsupported document type");
        }

        if ("SELECTED".equals(scope) && documentTypes.isEmpty()) {
            throw new IllegalArgumentException(
                    "No document types provided for selected scope");
        }

        if (analysis.rewrittenQuery() == null
                || analysis.rewrittenQuery().isBlank()) {
            throw new IllegalArgumentException(
                    "Rewritten query cannot be empty");
        }

        return new RetrievalPlan(
                intent,
                documentTypes,
                analysis.rewrittenQuery(),
                scope
        );
    }
}
