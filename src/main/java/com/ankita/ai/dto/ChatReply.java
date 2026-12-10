package com.ankita.ai.dto;

public record ChatReply(
        String question,
        String answer,
        String model
) {
}
