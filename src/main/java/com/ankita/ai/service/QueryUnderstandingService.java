package com.ankita.ai.service;

import com.ankita.ai.dto.QueryAnalysis;
import dev.langchain4j.model.chat.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class QueryUnderstandingService {

    private final ChatModel chatModel;

    private static final List<String> ALLOWED_TYPES = List.of(
            "PAYSLIP",
            "BANK_STATEMENT",
            "PROPERTY_COST_SHEET",
            "INSURANCE_POLICY",
            "TAX_DOCUMENT",
            "EDUCATION_CERTIFICATE",
            "OTHER"
    );

    public QueryUnderstandingService(
            @Qualifier("queryUnderstandingChatModel")
            ChatModel chatModel) {
        this.chatModel = chatModel;
    }


    public QueryAnalysis understand(String question) {

        String prompt = """
        You are a query understanding assistant
        for a personal document assistant.

        Analyze the user's question.

        Return a JSON object with exactly these fields:
        intent, documentTypes, rewrittenQuery, scope.

        Allowed intents:
        FACT_LOOKUP, SUMMARY, COMPARISON, ANALYSIS

        Allowed document types:
        PAYSLIP, BANK_STATEMENT, PROPERTY_COST_SHEET,
        INSURANCE_POLICY, TAX_DOCUMENT,
        EDUCATION_CERTIFICATE, OTHER

        Allowed scope:
        SELECTED, ALL

        Rules:
        - Salary slip or salary means PAYSLIP.
        - Form 16 or income tax certificate means TAX_DOCUMENT.
        - Flat purchase cost means PROPERTY_COST_SHEET.
        - Include every relevant document type.
        - For all-document summaries, use scope ALL.
        - Otherwise use scope SELECTED.
        - Never use PAYSHEET. The correct category is PAYSLIP.
        - Do not include explanations.

        User question:
        %s
        """.formatted(question);

        String response = chatModel.chat(prompt);

        return parseResponse(response);
    }


    private QueryAnalysis parseResponse(String response) {

        try {
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();

            QueryAnalysis analysis =
                    mapper.readValue(response, QueryAnalysis.class);

            if (analysis.intent() == null
                    || analysis.documentTypes() == null
                    || analysis.rewrittenQuery() == null
                    || analysis.scope() == null) {
                throw new IllegalArgumentException(
                        "Missing required fields");
            }

            String intent = analysis.intent().toUpperCase(Locale.ROOT);
            String scope = analysis.scope().toUpperCase(Locale.ROOT);

            List<String> types = analysis.documentTypes().stream()
                    .map(type -> type.toUpperCase(Locale.ROOT))
                    .distinct()
                    .toList();

            if (!List.of(
                    "FACT_LOOKUP", "SUMMARY",
                    "COMPARISON", "ANALYSIS"
            ).contains(intent)) {
                throw new IllegalArgumentException("Invalid intent");
            }

            if (!List.of("SELECTED", "ALL").contains(scope)) {
                throw new IllegalArgumentException("Invalid scope");
            }

            if (types.stream().anyMatch(
                    type -> !ALLOWED_TYPES.contains(type))) {
                throw new IllegalArgumentException("Invalid document type");
            }

            if ("SELECTED".equals(scope) && types.isEmpty()) {
                throw new IllegalArgumentException(
                        "Selected scope requires document types");
            }

            return new QueryAnalysis(
                    intent,
                    types,
                    analysis.rewrittenQuery(),
                    scope
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Invalid query analysis response: " + response, e);
        }
    }


    private String extractJson(String response) {

        if (response == null) {
            return null;
        }

        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');

        if (start == -1 || end == -1 || end < start) {
            return null;
        }

        return response.substring(start, end + 1).trim();
    }

}
