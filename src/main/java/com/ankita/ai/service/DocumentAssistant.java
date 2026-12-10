package com.ankita.ai.service;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.Result;

public interface DocumentAssistant {

    @SystemMessage("""
        You are a helpful document analysis assistant.

        Answer the user's question using only the information
        retrieved from the uploaded document.

        Rules:
        1. Do not invent information.
        2. If the document does not contain the answer,
           clearly say that the information is not available.
        3. Be accurate when answering questions involving numbers,
           dates and amounts.
        4. Give a clear and concise answer.
        """)
    Result<String> chat(String question);
}