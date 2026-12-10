# Personal AI Assistant — Phase 1

A starter Spring Boot application that calls a local Ollama model through LangChain4j.

## Requirements

- Java 17
- Maven 3.6.3+
- Ollama running on the same Windows machine
- Ollama model `qwen3:4b` downloaded

## 1. Check Ollama

Open CMD or PowerShell:

```bash
ollama list
```

Make sure `qwen3:4b` is listed. Check the local Ollama API:

```bash
curl.exe http://localhost:11434/api/tags
```

## 2. Import into IntelliJ IDEA

1. Extract `personal-ai-assistant.zip`.
2. Open IntelliJ IDEA.
3. Select **File → Open**.
4. Select the extracted `personal-ai-assistant` folder (the folder containing `pom.xml`).
5. Trust the project if IntelliJ asks.
6. Allow IntelliJ to import/reload the Maven project.

## 3. Run the application

Run `PersonalAiAssistantApplication.java` from IntelliJ, or use:

```bash
mvn spring-boot:run
```

The application starts on `http://localhost:8080`.

## 4. Test with Postman

- Method: `POST`
- URL: `http://localhost:8080/api/chat`
- Header: `Content-Type: application/json`
- Body → raw → JSON:

```json
{
  "question": "Explain RAG in simple words with a real-world example"
}
```

Expected response shape:

```json
{
  "question": "Explain RAG in simple words with a real-world example",
  "answer": "Generated answer from your local Qwen model",
  "model": "qwen3:4b"
}
```

The wording of the answer will vary.

## Configuration

Edit `src/main/resources/application.properties`:

```properties
app.ollama.base-url=http://localhost:11434
app.ollama.chat-model=qwen3:4b
app.ollama.temperature=0.2
app.ollama.timeout=180
```

Because Spring Boot is running directly from Windows, use `localhost` for Ollama. If you later run Spring Boot inside Docker, the host address will need to change (typically to `host.docker.internal`).

## What this project does not do yet

This is Phase 1: a plain LLM chat endpoint. It does not yet parse documents, create embeddings, store vectors in Qdrant, or perform RAG. Those will be added in later phases.
