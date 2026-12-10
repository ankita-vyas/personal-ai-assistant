# Personal AI Document Assistant --- Setup, Architecture & Troubleshooting Handbook

> **Purpose:** A reusable, step-by-step record of the local AI
> environment and Java RAG application built on this Windows machine.
> Keep this file as the project runbook and update the status sections
> whenever the setup changes.
>
> **Last documented:** 9 December 2026\
> **Environment:** Windows 11, 32 GB RAM, CPU-only (no dedicated GPU)\
> **Main goal:** A private, local-first assistant that can ingest
> personal documents, retrieve relevant information, and answer
> questions using those documents.

------------------------------------------------------------------------

## 1. What we are building

The project has two related tracks:

1.  **AnythingLLM trial / learning environment** --- a ready-made
    document-chat application running in Docker. It helped us understand
    document upload, parsing, chunking, embeddings, vector storage, and
    chat.
2.  **Our own Java application** --- a Spring Boot + LangChain4j RAG
    application. This is the custom implementation where we control
    document classification, metadata, query understanding, retrieval,
    and answer generation.

They are related, but they are not the same application and they do not
currently share the same vector database.

### High-level architecture

``` text
                         LOCAL WINDOWS MACHINE
┌────────────────────────────────────────────────────────────────────┐
│                                                                    │
│  Ollama (Windows host)                                             │
│  http://localhost:11434                                            │
│  ├── qwen3:4b   -> language generation / answers                   │
│  └── bge-m3     -> text embeddings                                 │
│                                                                    │
│       ▲                                  ▲                         │
│       │ host.docker.internal              │ localhost              │
│       │                                  │                         │
│  ┌────┴─────────────────┐        ┌───────┴──────────────────────┐  │
│  │ AnythingLLM          │        │ Java Spring Boot application  │  │
│  │ Docker container     │        │ localhost:8080                │  │
│  │ localhost:3001       │        │ LangChain4j 1.24.1             │  │
│  │                      │        │                               │  │
│  │ Uses LanceDB         │        │ Uses Qdrant                   │  │
│  │ for its workspace    │        │ localhost:6333 / gRPC 6334    │  │
│  └──────────────────────┘        └───────────────────────────────┘  │
│                                                                    │
│  Docker Desktop                                                   │
│  ├── qdrant container (running)                                    │
│  └── anythingllm container (running)                               │
└────────────────────────────────────────────────────────────────────┘
```

**Important distinction:** AnythingLLM currently uses its own LanceDB
workspace storage. Our Java application uses Qdrant. We intentionally
kept these separate while building and testing the custom Java RAG
pipeline.

------------------------------------------------------------------------

## 2. Machine prerequisites and tools

  -----------------------------------------------------------------------
  Component                           Setup / purpose
  ----------------------------------- -----------------------------------
  Windows 11                          Host operating system

  RAM                                 32 GB

  GPU                                 No dedicated GPU; models run on CPU

  Java                                Java 17

  IDE                                 IntelliJ IDEA

  Build tool                          Maven

  Docker Desktop                      Runs Qdrant and AnythingLLM
                                      containers

  Ollama                              Runs local language and embedding
                                      models

  LangChain4j                         Java framework for connecting the
                                      application to models and vector
                                      stores

  Qdrant                              Vector database used by the Java
                                      application

  AnythingLLM                         Separate document-chat application
                                      used for initial RAG
                                      learning/testing
  -----------------------------------------------------------------------

Check installations:

``` powershell
java -version
mvn -version
docker --version
docker compose version
ollama --version
```

The Java application was created as a Spring Boot Maven project named
`personal-ai-assistant`, using Java 17 and LangChain4j `1.24.1`.

------------------------------------------------------------------------

## 3. Ollama setup

### 3.1 What is Ollama?

Ollama is the local model runtime. It downloads and runs models on this
computer and exposes an HTTP API, normally at:

``` text
http://localhost:11434
```

Our Java application does not need to call an external hosted AI API for
its local model calls. It can send requests to the Ollama service on the
same machine.

Check the installed version:

``` powershell
ollama --version
```

### 3.2 TLS workaround used during setup

We encountered an Ollama download/startup TLS-related issue and used
this workaround.

1.  Find the Ollama icon in the Windows system tray near the clock.
2.  Right-click it and choose **Quit Ollama** so that the background
    server stops.
3.  Open a fresh Command Prompt (`cmd.exe`).
4.  Run:

``` cmd
set "GODEBUG=tlsmlkem=0"
ollama serve
```

Keep this command window open while using this manually started Ollama
server. The `set` command applies to that Command Prompt session and its
child process; it is not a permanent Windows environment-variable
setting.

Expected server message is similar to:

``` text
Listening on 127.0.0.1:11434
```

If Ollama reports that port `11434` is already in use, another Ollama
server is still running. Quit the tray application or stop the existing
server before starting another one. Do not start multiple servers on the
same port.

**Operational note:** When this workaround is needed, start Ollama using
the two commands above. If Ollama is already running normally as a
background service, do not launch a second `ollama serve` process.

### 3.3 Download the language model

Open a second PowerShell or Command Prompt window (leave the server
window running):

``` powershell
ollama pull qwen3:4b
```

What this model does:

-   Reads the retrieved document context.
-   Understands user questions.
-   Produces natural-language answers.
-   In our design, it is the main chat/generation model.

The model download completed successfully. The downloaded model was
approximately 2.5 GB in the recorded terminal output.

### 3.4 Download the embedding model

``` powershell
ollama pull bge-m3
```

What this model does:

-   Converts text into a numerical vector (embedding).
-   The same embedding model must be used consistently for document
    chunks and user queries.
-   It is used for semantic similarity search; it does not generate the
    final natural-language answer.

The download completed successfully. The recorded download was
approximately 1.2 GB.

### 3.5 Confirm downloaded models

``` powershell
ollama list
```

Expected models include:

``` text
qwen3:4b
bge-m3
```

### 3.6 Test Qwen3 directly

``` powershell
ollama run qwen3:4b
```

At the model prompt, enter:

``` text
Explain what RAG is with a simple example.
```

A response confirms that the language model can run. Exit the
interactive session with:

``` text
/bye
```

### 3.7 Test BGE-M3 embeddings through the HTTP API

Run this in PowerShell:

``` powershell
$body = @{
    model = "bge-m3"
    input = "My MCA semester 1 marks are 720 out of 1000"
} | ConvertTo-Json

Invoke-RestMethod `
    -Uri "http://localhost:11434/api/embed" `
    -Method Post `
    -ContentType "application/json" `
    -Body $body
```

The response should contain a numerical embedding vector.

We confirmed that BGE-M3 returned **1024 dimensions**. That dimension is
important because the Qdrant collection must be created with the same
vector size.

### 3.8 Model responsibilities --- do not mix them up

  -----------------------------------------------------------------------
  Model                   Responsibility          Used for
  ----------------------- ----------------------- -----------------------
  `qwen3:4b`              Chat / text generation  Query understanding and
                                                  final answers

  `bge-m3`                Embedding generation    Converting document
                                                  chunks and questions
                                                  into vectors
  -----------------------------------------------------------------------

**Important lesson from AnythingLLM:** We initially selected `qwen3:4b`
as the embedding model. Ingestion reached text splitting but embedding
failed. We corrected the configuration to use `bge-m3` for embeddings
and retained `qwen3:4b` for chat generation.

------------------------------------------------------------------------

## 4. Docker Desktop setup

### 4.1 What Docker is doing in this project

Docker runs services in isolated containers so we do not need to install
and manually manage every service directly on Windows.

We use Docker Desktop to run:

-   **Qdrant** --- vector database for the Java application.
-   **AnythingLLM** --- a separate document-chat application for
    learning and testing.

Ollama is running on Windows itself, not in either of these containers.

### 4.2 Docker Desktop verification

Open Docker Desktop and select **Containers**.

The screenshot captured on 9 December 2026 showed:

  ---------------------------------------------------------------------------
  Container             State in          Port shown        Purpose
                        screenshot                          
  --------------------- ----------------- ----------------- -----------------
  `qdrant`              Running (green    `6333:6333`;      Java
                        indicator)        another port is   application's
                                          also exposed      vector database

  `anythingllm`         Running (green    `3001:3001`       AnythingLLM web
                        indicator)                          application

  `heuristic_dhaw...`   Stopped           No running port   Stopped
                                          shown             container; exact
                                                            purpose not
                                                            established from
                                                            screenshot

  `sad_khorana`         Stopped           No running port   Stopped
                                          shown             container; exact
                                                            purpose not
                                                            established from
                                                            screenshot

  `cranky_gauss`        Stopped           No running port   Stopped
                                          shown             container; exact
                                                            purpose not
                                                            established from
                                                            screenshot
  ---------------------------------------------------------------------------

The three stopped containers have automatically generated names in the
screenshot. Do not delete them just because they are stopped; inspect
their image and configuration first if cleanup is needed.

The screenshot also showed Docker reporting 14 CPUs available,
approximately 0.64% aggregate container CPU usage, and approximately
582.91 MB container memory usage at that moment. These are point-in-time
readings, not fixed resource requirements.

### 4.3 Docker commands used

Check Docker:

``` powershell
docker --version
docker compose version
docker ps
docker ps -a
```

-   `docker ps` lists running containers.
-   `docker ps -a` lists running and stopped containers.

### 4.4 Create persistent Docker volumes

We created a named volume for Qdrant:

``` powershell
docker volume create qdrant_storage
```

We also created a named volume for AnythingLLM:

``` powershell
docker volume create anythingllm_storage
```

A Docker volume keeps application data outside the container's writable
layer. This means deleting/recreating a container does not automatically
delete the data stored in its named volume.

Inspect volumes:

``` powershell
docker volume ls
docker volume inspect qdrant_storage
docker volume inspect anythingllm_storage
```

Do not remove these volumes during ordinary container restarts. Removing
a volume can permanently remove the stored database/application data.

------------------------------------------------------------------------

## 5. Qdrant installation and configuration

### 5.1 What is Qdrant?

Qdrant is a vector database. It stores embeddings and associated payload
metadata.

In our RAG application:

1.  A document is parsed into text.
2.  Text is divided into smaller chunks.
3.  BGE-M3 converts each chunk into a 1024-dimensional vector.
4.  Qdrant stores the vector and payload metadata.
5.  A user question is embedded using BGE-M3.
6.  Qdrant finds similar stored vectors and returns relevant chunks.

Qdrant is not the language model. It finds relevant information; Qwen3
generates the answer.

### 5.2 Pull and run Qdrant

The commands used were:

``` powershell
docker volume create qdrant_storage

docker run -d `
  --name qdrant `
  -p 127.0.0.1:6333:6333 `
  -p 127.0.0.1:6334:6334 `
  -v qdrant_storage:/qdrant/storage `
  qdrant/qdrant
```

PowerShell uses the backtick (`` ` ``) as a line-continuation character.
If using Command Prompt, use a single line or CMD's `^` continuation
character instead.

Ports:

  Port     Purpose
  -------- -------------------------------
  `6333`   Qdrant HTTP API and dashboard
  `6334`   Qdrant gRPC API

The Docker Desktop screenshot showed the Qdrant container running and
port `6333` published. The original `docker run` command also publishes
`6334`.

Open the Qdrant dashboard:

``` text
http://localhost:6333/dashboard
```

The dashboard can be used to inspect collections and stored points.

### 5.3 Verify Qdrant

``` powershell
docker ps
```

You should see a running container named `qdrant`.

You can also open:

``` text
http://localhost:6333
```

The service should respond with Qdrant information.

### 5.4 Collection created for the Java application

Our Java application is configured to use:

``` text
Collection: personal_ai_documents
Vector size: 1024
Distance: Cosine
```

Why 1024? BGE-M3 returns 1024-dimensional embeddings. The vector size in
Qdrant must match the embedding model's output dimension.

Why Cosine? Cosine similarity compares the direction/orientation of
vectors and is a common similarity measure for semantic text embeddings.

The collection is for the custom Java application. AnythingLLM currently
uses its own LanceDB storage.

### 5.5 Qdrant persistence

The volume mapping:

``` text
qdrant_storage:/qdrant/storage
```

means Qdrant's database files are persisted in the Docker named volume
`qdrant_storage`.

Useful commands:

``` powershell
docker logs qdrant
docker restart qdrant
docker stop qdrant
docker start qdrant
```

Use `docker stop` / `docker start` for a normal stop and restart. Do not
remove the volume unless you intentionally want to delete the persisted
Qdrant data.

------------------------------------------------------------------------

## 6. AnythingLLM installation and setup

### 6.1 What is AnythingLLM?

AnythingLLM is a ready-made application for chatting with documents. It
provides a UI and handles much of the RAG workflow for you:

-   Upload documents.
-   Parse document text.
-   Split text into chunks.
-   Generate embeddings.
-   Store vectors.
-   Retrieve relevant chunks for a question.
-   Send context to an LLM and produce an answer.

We used it first to learn and validate the RAG concepts before
implementing our own Java pipeline.

### 6.2 Pull the AnythingLLM image

``` powershell
docker pull mintplexlabs/anythingllm:latest
```

Create the persistent storage volume:

``` powershell
docker volume create anythingllm_storage
```

The container is named `anythingllm` in Docker Desktop and is currently
running.

**Note about the exact run command:** The commands recorded in our setup
notes include the image pull and volume creation, but not the complete
original `docker run` command or all environment variables used to
create the current container. Do not recreate the container using
guessed settings. If the container needs to be rebuilt, inspect its
current configuration first:

``` powershell
docker inspect anythingllm
```

The official image's required storage/environment configuration should
be retained. Earlier, a Docker startup attempt produced a missing
`STORAGE_DIR` configuration error; this was a container configuration
issue, not an Ollama model issue.

### 6.3 Open the AnythingLLM UI

Open:

``` text
http://localhost:3001/onboarding
```

After onboarding, the UI is available at:

``` text
http://localhost:3001
```

Workspace created:

``` text
My Personal AI Assistant
```

### 6.4 Connect AnythingLLM to Ollama on Windows

Because AnythingLLM runs inside Docker and Ollama runs directly on
Windows, `localhost` inside the AnythingLLM container refers to the
container itself --- not the Windows host.

Use this host address from the container:

``` text
http://host.docker.internal:11434
```

This is the important Docker Desktop hostname that allows a container to
reach a service running on the Windows host.

### 6.5 Configure the two models correctly

In AnythingLLM, keep the model responsibilities separate:

-   LLM provider/model: Ollama / `qwen3:4b`
-   Embedding provider/model: Ollama / `bge-m3`
-   Ollama base URL from the container:
    `http://host.docker.internal:11434`

Do not select Qwen3 as the embedding model. Qwen3 generates answers;
BGE-M3 generates embeddings.

### 6.6 Upload and embed a document

The workflow used in the AnythingLLM UI:

1.  Open the `My Personal AI Assistant` workspace.
2.  Upload a document.
3.  Move the uploaded document into the workspace.
4.  Select **Save and Embed**.
5.  Wait for parsing, chunking, embedding, and vector storage to finish.
6.  Ask a question whose answer is present in the document.

AnythingLLM was observed parsing and splitting a test document. The
first embedding attempt failed because Qwen3 had been selected as the
embedder. We corrected the model mapping to BGE-M3 and retried.

### 6.7 AnythingLLM vector storage versus Qdrant

For the current project setup:

  Application                   Vector store
  ----------------------------- -----------------------------------------------------
  AnythingLLM                   LanceDB (its workspace vector storage in our setup)
  Custom Java Spring Boot app   Qdrant (`personal_ai_documents`)

We did not configure AnythingLLM to use our Java application's Qdrant
collection. They are separate experiments/applications.

------------------------------------------------------------------------

## 7. Java Spring Boot application

### 7.1 Project details

  Setting            Value
  ------------------ -------------------------
  Project name       `personal-ai-assistant`
  Language           Java
  Java version       17
  Framework          Spring Boot
  Build              Maven
  AI framework       LangChain4j `1.24.1`
  Chat model         Ollama `qwen3:4b`
  Embedding model    Ollama `bge-m3`
  Vector database    Qdrant
  Application port   `8080`

The application runs on Windows and connects to Ollama and Qdrant
through their local endpoints.

### 7.2 Application configuration

The known `application.properties` configuration:

``` properties
spring.application.name=personal-ai-assistant
server.port=8080

app.ollama.base-url=http://localhost:11434
app.ollama.chat-model=qwen3:4b
app.ollama.temperature=0.2
app.ollama.timeout=600
app.ollama.embedding-model=bge-m3

app.qdrant.host=localhost
app.qdrant.port=6334
app.qdrant.collection=personal_ai_documents
```

The chat timeout is set to 600 seconds because local CPU-based
generation can take time.

### 7.3 What each application component does

  -----------------------------------------------------------------------
  Component                           Responsibility
  ----------------------------------- -----------------------------------
  Controller                          Exposes HTTP endpoints and receives
                                      user requests

  Document ingestion service          Parses uploaded files and
                                      orchestrates ingestion

  Document type detector              Identifies the document category

  Embedding model                     Converts text chunks into vectors

  Embedding store / Qdrant            Persists vectors and metadata

  Query understanding service         Understands the user's question and
                                      predicts intent/document types

  Retrieval planner                   Validates the analysis and
                                      determines the retrieval plan

  Document search service             Searches Qdrant for relevant chunks

  Context aggregator                  Combines retrieved chunks for the
                                      answer model

  RAG answer service                  Generates a grounded answer from
                                      the retrieved context
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 8. Document ingestion pipeline

### 8.1 What happens when a document is uploaded?

``` text
User uploads PDF
      |
      v
Spring Boot upload endpoint
      |
      v
Read and parse PDF
      |
      v
Extract document text
      |
      v
DocumentTypeDetector
      |
      v
Assign metadata
(documentId, fileName, documentType)
      |
      v
Split text into chunks
      |
      v
BGE-M3 creates an embedding for each chunk
      |
      v
Store vectors + payload metadata in Qdrant
      |
      v
Document is searchable
```

### 8.2 Why chunking is needed

A PDF can contain many pages and a large amount of text. Sending the
entire document to the language model for every question is inefficient
and may exceed the model's context capacity.

Chunking divides extracted text into smaller pieces. Each chunk is
embedded and stored. At question time, the application retrieves only
the chunks most relevant to the question.

### 8.3 Metadata stored with document chunks

The ingestion flow assigns these metadata values:

-   `documentId` --- identifies the uploaded document.
-   `fileName` --- original uploaded filename.
-   `documentType` --- category assigned by the detector.

Metadata is important because it lets the retrieval layer restrict
search to the relevant document or document category instead of
searching every chunk indiscriminately.

### 8.4 Document categories currently used

The query understanding design includes:

``` text
PAYSLIP
BANK_STATEMENT
PROPERTY_COST_SHEET
INSURANCE_POLICY
TAX_DOCUMENT
EDUCATION_CERTIFICATE
OTHER
```

Strong identifier checks in `DocumentTypeDetector` currently include:

-   Form 16 / Form No. 16 / certificate under Section 203 →
    `TAX_DOCUMENT`
-   Payslip / salary slip → `PAYSLIP`
-   Cost sheet together with carpet area or base rate →
    `PROPERTY_COST_SHEET`

If a strong identifier does not match, the detector can use the LLM
classification fallback.

### 8.5 Documents successfully tested

The following types were successfully classified and uploaded/indexed in
our tests:

  Example document                        Detected type
  --------------------------------------- -----------------------
  October 2021 payslip                    `PAYSLIP`
  Form 16                                 `TAX_DOCUMENT`
  Shriram Sapphire apartment cost sheet   `PROPERTY_COST_SHEET`

One successful upload response included a generated `documentId`,
filename, detected document type, extracted character count, and a
successful indexing message.

Do not treat the contents of those sample documents as current
information. In particular, a 2021 payslip is historical data.

------------------------------------------------------------------------

## 9. RAG --- how answering a question works

RAG means **Retrieval-Augmented Generation**.

Instead of asking the LLM to answer only from its training knowledge,
the application first searches our own documents and then gives the
retrieved text to the LLM as context.

### 9.1 RAG query flow

``` text
User question
     |
     v
QueryUnderstandingService
     |
     |-- intent
     |-- documentTypes
     |-- rewrittenQuery
     |-- scope
     v
RetrievalPlanner
     |
     |-- validates allowed values
     |-- creates retrieval plan
     v
DocumentSearchService
     |
     v
BGE-M3 embeds the search query
     |
     v
Qdrant vector search + metadata filter
     |
     v
Relevant text chunks
     |
     v
ContextAggregator
     |
     v
RagAnswerService
     |
     v
Qwen3 generates final answer using retrieved context
     |
     v
Response to user
```

### 9.2 Why query understanding is needed

A user may ask a question without naming the document.

Examples:

  -----------------------------------------------------------------------
  User question                       Likely document type
  ----------------------------------- -----------------------------------
  What is my net salary?              `PAYSLIP`

  What is my total taxable income?    `TAX_DOCUMENT`

  What is the total cost of my flat?  `PROPERTY_COST_SHEET`

  Compare my salary with my flat cost `PAYSLIP` + `PROPERTY_COST_SHEET`

  Summarise all my documents          All permitted document types
  -----------------------------------------------------------------------

We do not want a large collection of hardcoded
`if (question.contains(...))` rules. The LLM interprets the question;
Java validates the result and performs the actual search.

### 9.3 Query analysis structure

The DTO used for the analysis is:

``` java
public record QueryAnalysis(
    String intent,
    List<String> documentTypes,
    String rewrittenQuery,
    String scope
) {}
```

Known intent values:

``` text
FACT_LOOKUP
SUMMARY
COMPARISON
ANALYSIS
```

Known scope values:

``` text
SELECTED
ALL
```

The query-understanding model is expected to return a small JSON object,
for example:

``` json
{
  "intent": "COMPARISON",
  "documentTypes": [
    "PAYSLIP",
    "PROPERTY_COST_SHEET"
  ],
  "rewrittenQuery": "Compare my salary with my flat cost",
  "scope": "SELECTED"
}
```

### 9.4 Why two ChatModel beans are used

We encountered a problem where Qwen3 returned explanatory text or
reasoning instead of clean JSON. Jackson could not deserialize that
response directly.

The design separates the two LLM jobs:

**A. `queryUnderstandingChatModel`**

-   Used by `QueryUnderstandingService`.
-   Configured for JSON output.
-   Uses `think(false)` and `ResponseFormat.JSON` in the proposed
    LangChain4j Ollama configuration.
-   Intended to return machine-readable query analysis.

**B. `chatModel`**

-   Used by the final answer service and other normal text-generation
    tasks.
-   Remains a normal text model.
-   Must not be forced into JSON mode because the final RAG answer
    should be readable prose.

The normal `chatModel` is marked `@Primary` so that services injecting
an unqualified `ChatModel` receive the normal text-generation model.

The query-understanding service should explicitly qualify its
constructor dependency:

``` java
public QueryUnderstandingService(
        @Qualifier("queryUnderstandingChatModel") ChatModel chatModel) {
    this.chatModel = chatModel;
}
```

Required import:

``` java
import org.springframework.beans.factory.annotation.Qualifier;
```

The configuration uses:

``` java
import dev.langchain4j.model.chat.request.ResponseFormat;
```

**Status note:** The separate-bean configuration was the latest proposed
fix for a Spring startup error saying that no bean named
`queryUnderstandingChatModel` was available. The latest conversation did
not yet confirm that the application successfully restarted after
applying that fix.

### 9.5 Retrieval planner responsibilities

The retrieval planner should:

1.  Receive the `QueryAnalysis`.
2.  Validate `intent`, `scope`, and every document type against the
    application's allowed values.
3.  Decide whether the query needs one document type, several document
    types, or all permitted types.
4.  Pass a safe plan to the search service.

The LLM must not directly create arbitrary Qdrant filter expressions.

For a future multi-user application, access control must come from
authenticated server-side identity (for example, a `userId` or
`tenantId`), not from the LLM's output. Even an `ALL` search must be
restricted to documents the authenticated user is allowed to access.

### 9.6 Document search service

The search service uses:

-   Qdrant embedding store.
-   BGE-M3 embedding model.
-   A query.
-   A metadata filter such as `documentType` or `documentId`.
-   A maximum result count and minimum similarity score.

The existing document-specific search method filters by `documentId`. A
second method was added to search by a list of document types.

The multi-type method loops through requested types, retrieves chunks
for each type, and combines distinct results. The user confirmed that
searching `PAYSLIP` plus `PROPERTY_COST_SHEET` returned six chunks.

**Known implementation limitation:** The simple multi-type method
handles selected document types. The `scope = ALL` behavior still needs
to be implemented as an unfiltered-by-document-type search (while
retaining any server-side authorization filter). Do not assume `ALL` is
complete until that code is implemented and tested.

### 9.7 Context aggregation

The context aggregator combines the retrieved chunks into one context
string for the answer model. It should:

-   Ignore null or blank chunks.
-   Remove exact duplicate chunks.
-   Keep clear separators between chunks.
-   Preserve source metadata if source-aware citations are added later.

A simple initial implementation joined chunks with a separator such as:

``` text
--- DOCUMENT CHUNK ---
```

### 9.8 Final answer generation

The final answer service receives:

-   The user's original question.
-   The aggregated retrieved document context.

It sends both to the normal text-generation `chatModel`.

The answer prompt should instruct the model to:

-   Answer directly using only the supplied context.
-   Avoid showing internal reasoning.
-   Never invent missing values.
-   Mention relevant dates.
-   Distinguish monthly from annual salary.
-   Distinguish a property's consideration amount, agreement value, and
    total unit cost.
-   State when information is missing or ambiguous.
-   Use a concise table for comparisons when useful.
-   Return only the final answer.

**Important:** `chatModel.chat(prompt)` returns a `String` in the API
usage we tested. Do not chain `.aiMessage().text()` onto that `String`.

The normal chat model was configured with a larger output allowance
(`numPredict(1000)`) to reduce premature truncation. A larger token
limit does not guarantee a complete answer; prompt length, context size,
model behavior, and Ollama settings still matter.

------------------------------------------------------------------------

## 10. API endpoints and tests

The following application routes were used during development.

  ------------------------------------------------------------------------------
  Endpoint                       Purpose                 Test
  ------------------------------ ----------------------- -----------------------
  `POST /api/chat`               Direct chat with the    Confirmed working
                                 LLM                     

  `POST /api/documents/upload`   Upload and index a      Confirmed working
                                 document                

  `POST /api/rag/ask`            Query-aware RAG flow    Retrieval and analysis
                                                         tested; final answer
                                                         formatting still being
                                                         refined

  `POST /api/chat/ask`           Earlier RAG route used  Previously used
                                 in development          
  ------------------------------------------------------------------------------

### 10.1 Direct chat request

``` http
POST http://localhost:8080/api/chat
Content-Type: application/json
```

``` json
{
  "question": "Explain what RAG is."
}
```

Use `Content-Type: application/json`. An earlier
`415 Unsupported Media Type` error was caused by sending a request with
the wrong/missing content type.

### 10.2 Upload a document

``` http
POST http://localhost:8080/api/documents/upload
Content-Type: multipart/form-data
```

Use the multipart field expected by the controller (the upload field in
the implementation) and attach a PDF.

A successful response included fields such as:

``` json
{
  "documentId": "<generated-id>",
  "fileName": "<uploaded-file-name>",
  "documentType": "PAYSLIP",
  "extractedCharacters": 1136,
  "message": "Document successfully indexed"
}
```

The values above illustrate the response shape; a new upload will have
its own ID, filename, and extracted character count.

### 10.3 Ask a RAG question

``` http
POST http://localhost:8080/api/rag/ask
Content-Type: application/json
```

``` json
{
  "question": "Compare my salary with my flat cost"
}
```

A successful query-understanding result during testing was equivalent
to:

``` json
{
  "intent": "COMPARISON",
  "documentTypes": [
    "PAYSLIP",
    "PROPERTY_COST_SHEET"
  ],
  "rewrittenQuery": "Compare my salary with my flat cost",
  "scope": "SELECTED"
}
```

The retrieval service returned six chunks across the payslip and
property cost sheet. The final generated answer was observed to stop
partway through, so answer completeness/formatting remains a test item.

------------------------------------------------------------------------

## 11. Known troubleshooting history

### 11.1 Ollama port already in use

**Symptom:** `ollama serve` reports that port `11434` is already in use.

**Cause:** The Ollama tray application or another Ollama server process
is already listening on that port.

**Resolution:** Quit Ollama from the system tray before manually
starting `ollama serve`. Do not start a second server.

### 11.2 TLS-related model download issue

**Symptom:** Model download encountered a TLS-related issue.

**Workaround used:**

``` cmd
set "GODEBUG=tlsmlkem=0"
ollama serve
```

Run it in the same CMD window and keep that window open.

### 11.3 AnythingLLM embedding failure

**Symptom:** AnythingLLM parsed and split the document but failed during
embedding.

**Cause:** `qwen3:4b` had been selected as the embedding model.

**Resolution:**

``` powershell
ollama pull bge-m3
```

Configure Qwen3 for LLM/chat and BGE-M3 for embeddings. From the
AnythingLLM container, use:

``` text
http://host.docker.internal:11434
```

### 11.4 AnythingLLM Docker storage configuration

**Symptom:** A Docker startup attempt complained that `STORAGE_DIR` was
missing.

**Cause:** The container was missing a required storage configuration.

**Resolution:** Preserve the working container configuration and inspect
it before recreating:

``` powershell
docker inspect anythingllm
```

The exact complete original `docker run` command is not captured in this
handbook, so do not reconstruct it from assumptions.

### 11.5 Spring Boot HTTP 415

**Symptom:** Direct chat endpoint returned `415 Unsupported Media Type`.

**Cause:** The request did not use the expected JSON content type.

**Resolution:** Send:

``` http
Content-Type: application/json
```

and a JSON request body.

### 11.6 LangChain4j `aiMessage()` compile error

**Symptom:** `Cannot resolve method 'aiMessage' in 'String'`.

**Cause:** The code was treating the result of `chatModel.chat(prompt)`
as a response object even though that call returns a `String` in the API
usage in this project.

**Resolution:**

``` java
String response = chatModel.chat(prompt);
```

Do not append `.aiMessage().text()`.

### 11.7 Query understanding returned prose instead of JSON

**Symptom:** Jackson reported an invalid classification/query-analysis
response because Qwen3 returned explanatory text before or instead of
the JSON.

**Resolution being applied:** Create a dedicated
`queryUnderstandingChatModel` configured for JSON output and disable
thinking for that structured-output call. Keep the normal chat model
separate for final answers.

### 11.8 Missing qualified Spring bean

**Symptom:**

``` text
No qualifying bean of type ChatModel available
Dependency annotations: @Qualifier("queryUnderstandingChatModel")
Candidates found: chatModel
```

**Cause:** The service requested a bean named
`queryUnderstandingChatModel`, but the configuration only declared
`chatModel`.

**Fix:** Add a second `@Bean` method named
`queryUnderstandingChatModel()` and ensure the service constructor uses
the same qualifier. The latest proposed config also keeps the normal
chat bean as `@Primary`.

**Status:** Fix proposed; successful restart not yet confirmed in the
recorded conversation.

### 11.9 Final RAG answer stopped partway through

**Symptom:** The query analysis and retrieval succeeded, but the answer
ended partway through a sentence.

**Potential areas to verify:**

-   The normal chat model's `numPredict` output allowance.
-   Ollama generation response and stop reason.
-   Prompt instructions and context size.
-   Whether the final answer service is accidentally using the
    JSON-configured model.
-   Whether the retrieved chunks contain fragmented table content.

Do not assume this is a Qdrant retrieval failure: the test already
returned relevant chunks.

------------------------------------------------------------------------

## 12. Current status --- 9 December 2026

  ----------------------------------------------------------------------------
  Area                    Status                  Notes
  ----------------------- ----------------------- ----------------------------
  Windows / Java / Maven  Set up                  Java 17 and Maven project
  / IntelliJ                                      

  Ollama                  Installed               Local API at port `11434`

  Qwen3 4B                Downloaded and tested   Chat model

  BGE-M3                  Downloaded and tested   Embedding model; 1024
                                                  dimensions

  Docker Desktop          Running                 Screenshot shows Qdrant and
                                                  AnythingLLM active

  Qdrant                  Running                 Port `6333`; gRPC `6334`;
                                                  persistent volume

  Qdrant collection       Created/configured      `personal_ai_documents`,
                                                  1024 dimensions, Cosine

  AnythingLLM             Running                 Port `3001`; workspace
                                                  `My Personal AI Assistant`

  AnythingLLM → Ollama    Configured              Container reaches Windows
                                                  host via
                                                  `host.docker.internal`

  AnythingLLM embedding   Corrected model mapping BGE-M3 for embeddings, Qwen3
                                                  for chat

  Spring Boot app         Started and endpoints   Port `8080`
                          tested                  

  Direct `/api/chat`      Working                 JSON request

  PDF upload and          Working                 Payslip, Form 16, property
  classification                                  cost sheet

  Qdrant retrieval        Working                 Six chunks returned for a
                                                  two-type comparison test

  Query analysis          Previously returned     Dedicated JSON model bean
                          expected analysis       fix is the latest change

  Qualified JSON model    Needs confirmation      Startup error occurred
  bean                                            before adding the second
                                                  bean

  Final RAG answer        Needs refinement        One response was
                                                  truncated/incomplete

  `scope = ALL` retrieval Not complete            Selected document-type
                                                  retrieval works; ALL
                                                  behavior still needs
                                                  implementation

  Source citations in     Future enhancement      Preserve filename/page/chunk
  answers                                         references through retrieval
  ----------------------------------------------------------------------------

------------------------------------------------------------------------

## 13. Daily startup and shutdown runbook

### 13.1 Start the services

1.  Start Docker Desktop and wait until the engine is ready.
2.  Confirm containers:

``` powershell
docker ps
```

3.  If needed, start the existing containers:

``` powershell
docker start qdrant
docker start anythingllm
```

4.  Confirm Ollama is running:

``` powershell
ollama list
```

If using the TLS workaround and Ollama is not already running, open CMD
and run:

``` cmd
set "GODEBUG=tlsmlkem=0"
ollama serve
```

5.  Confirm Qdrant dashboard:

``` text
http://localhost:6333/dashboard
```

6.  Confirm AnythingLLM:

``` text
http://localhost:3001
```

7.  Start the Spring Boot application from IntelliJ or Maven:

``` powershell
mvn spring-boot:run
```

8.  Test the API at:

``` text
http://localhost:8080
```

### 13.2 Stop the services safely

-   Stop the Spring Boot process from IntelliJ or its terminal.
-   Stop containers if you want to release Docker resources:

``` powershell
docker stop anythingllm
docker stop qdrant
```

-   Quit Ollama from the system tray if you no longer need it.

Stopping a container is not the same as deleting it. Avoid `docker rm`,
`docker volume rm`, or pruning commands unless you deliberately intend
to remove containers or data.

### 13.3 Quick health checklist

``` powershell
ollama list
docker ps
docker volume ls
```

Then check:

-   Ollama API: `http://localhost:11434`
-   Qdrant dashboard: `http://localhost:6333/dashboard`
-   AnythingLLM UI: `http://localhost:3001`
-   Spring Boot app: `http://localhost:8080`

------------------------------------------------------------------------

## 14. Important concepts to remember

### LLM versus embedding model

-   An LLM such as Qwen3 generates and understands text.
-   An embedding model such as BGE-M3 turns text into vectors.
-   A vector database such as Qdrant stores vectors and searches for
    similar vectors.
-   These are three different responsibilities.

### RAG versus fine-tuning

RAG retrieves relevant content from our documents at question time and
gives it to the model as context. It does not train Qwen3 on our
personal documents.

### Chunk versus document

A document is the uploaded file. A chunk is one smaller text segment
created from that document for embedding and retrieval. One document can
produce many chunks.

### Embedding versus similarity search

An embedding is a numerical representation of text. Similarity search
compares the question vector with stored chunk vectors to find
semantically related text.

### Metadata filter versus vector similarity

Vector similarity finds semantically related chunks. Metadata filters
restrict which records can be considered, for example to a particular
`documentId` or `documentType`. Both can be used together.

### AnythingLLM versus our Java application

AnythingLLM is a prebuilt product that manages much of the RAG flow. Our
Java application is the custom implementation where we build and control
the ingestion, query analysis, retrieval plan, search, and answer
generation.

------------------------------------------------------------------------

## 15. Next development milestones

These are the remaining tasks identified during development; they are
not all completed.

1.  Confirm the new `queryUnderstandingChatModel` bean compiles and
    Spring Boot starts.
2.  Test JSON query analysis repeatedly with fact lookup, summary,
    comparison, and analysis questions.
3.  Complete `scope = ALL` retrieval while retaining safe server-side
    access filters.
4.  Improve final answer completeness and formatting; inspect Ollama
    output/stop reason when an answer is truncated.
5.  Preserve source metadata with each retrieved chunk so answers can
    identify source filenames and, where available, page numbers.
6.  Add tests for missing documents, no matching chunks, ambiguous
    questions, multiple matching document types, and malformed model
    output.
7.  Keep LLM-generated retrieval plans constrained to known document
    types and supported operations.
8.  Before making this a multi-user application, enforce user/tenant
    authorization in Java and apply it to every Qdrant search.
9.  Add a user interface after the backend RAG flow is stable.

------------------------------------------------------------------------

## 16. Quick command reference

``` powershell
# Versions
java -version
mvn -version
docker --version
docker compose version
ollama --version

# Ollama models
ollama list
ollama pull qwen3:4b
ollama pull bge-m3
ollama run qwen3:4b

# Docker containers
docker ps
docker ps -a
docker start qdrant
docker start anythingllm
docker stop qdrant
docker stop anythingllm
docker logs qdrant
docker inspect anythingllm

# Docker volumes
docker volume ls
docker volume create qdrant_storage
docker volume create anythingllm_storage

# Start Qdrant (only if the container does not already exist)
docker run -d --name qdrant -p 127.0.0.1:6333:6333 -p 127.0.0.1:6334:6334 -v qdrant_storage:/qdrant/storage qdrant/qdrant

# Start Spring Boot
mvn spring-boot:run
```

### Local URLs

  Service                  URL
  ------------------------ ------------------------------------
  Ollama API               `http://localhost:11434`
  Qdrant dashboard         `http://localhost:6333/dashboard`
  AnythingLLM onboarding   `http://localhost:3001/onboarding`
  AnythingLLM UI           `http://localhost:3001`
  Spring Boot              `http://localhost:8080`

------------------------------------------------------------------------

## 17. Documentation maintenance notes

When changing the setup, update:

-   Model names and versions.
-   Java, Spring Boot, and LangChain4j versions.
-   Docker container names, ports, volumes, and image tags.
-   Qdrant collection name, vector dimensions, and distance metric.
-   API endpoint paths and request examples.
-   Which features are confirmed working versus still under development.
-   Any new errors and the exact fix that resolved them.

**Data safety:** This is intended as a local-first setup, but "local"
does not automatically mean every application setting is private or that
data is backed up. Keep the machine secure, review any cloud/telemetry
integrations before enabling them, and back up important documents and
Docker volumes. Do not commit personal documents, secrets, API keys, or
real financial data to Git.
