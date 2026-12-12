# StudyMate – AI-Powered PDF Chatbot with RAG

StudyMate is a full-stack study assistant. You upload a PDF, StudyMate extracts the text,
splits it into chunks, stores an embedding for every chunk, and answers your questions from
the most similar chunks. Answers include the file name and page number of the sources.

The RAG pipeline is real: no keyword matching and no hardcoded answers.

```
PDF upload
   -> PDFBox text extraction (per page)
   -> text chunking (1000 chars, 200 chars overlap, page number kept)
   -> Gemini embeddings (gemini-embedding-001)
   -> Spring AI SimpleVectorStore (cosine similarity)
   -> similarity search for the question
   -> Gemini chat model (gemini-2.5-flash) answers from the retrieved context
```

## Tech stack

| Part      | Technology                                                        |
|-----------|-------------------------------------------------------------------|
| Backend   | Java 17, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Maven    |
| AI / RAG  | Spring AI 1.1.8 (Gemini chat + embeddings, SimpleVectorStore)      |
| PDF       | Apache PDFBox 3.0.8                                               |
| Database  | H2 (file based, document metadata + chunk ids)                    |
| Frontend  | React 18, Vite 5, JavaScript, Axios, plain CSS                    |
| LLM       | Google Gemini API (API key from Google AI Studio)                 |

## Project structure

```
studymate/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/studymate/
│       │   ├── controller/     DocumentController, ChatController
│       │   ├── service/        DocumentService, PdfProcessingService, TextChunker, RagService, ChatService
│       │   ├── repository/     DocumentRepository, DocumentChunkRepository
│       │   ├── model/          StudyDocument, DocumentChunk, PdfPage, TextChunk
│       │   ├── dto/            request / response records
│       │   ├── config/         AppProperties, AiConfig, WebConfig (CORS)
│       │   └── exception/      GlobalExceptionHandler + custom exceptions
│       ├── main/resources/application.yml
│       └── test/java/com/studymate/   unit + controller tests
└── frontend/
    ├── src/App.jsx, src/api.js
    ├── src/components/  DocumentUpload, DocumentList, ChatPanel
    └── vite.config.js   (/api proxy -> http://localhost:8080)
```

Runtime data (not in git): `backend/data/studymate.mv.db`, `backend/data/uploads/*.pdf`,
`backend/data/vector-store.json`.

## Before you start

Install these:

1. **Java 17 or newer** – check with `java -version`.
2. **Maven 3.9+** – check with `mvn -v`. (Or use the Maven wrapper if your IDE has one.)
3. **Node.js 18+ and npm** – check with `node -v` and `npm -v`.
4. **A Gemini API key** – get one for free at <https://aistudio.google.com/app/apikey>.

### Set the API key

The backend reads the key from the `GEMINI_API_KEY` environment variable. Do not put the
key in a file that goes to git.

Windows PowerShell (current window only):

```powershell
$env:GEMINI_API_KEY = "your-key-here"
```

Git Bash:

```bash
export GEMINI_API_KEY="your-key-here"
```

The key is used for two models:

- `gemini-2.5-flash` makes the answer.
- `gemini-embedding-001` makes the vectors for the chunks and the question.

## Run the backend

```bat
cd studymate\backend
set GEMINI_API_KEY=your-key-here
mvn spring-boot:run
```

The API starts on <http://localhost:8080>. The H2 console is at
<http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:file:./data/studymate`, user `sa`, empty password).

## Run the frontend

Open a second terminal:

```bat
cd studymate\frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite forwards `/api` requests to the backend on port 8080.
If port 5173 is already used, Vite takes the next free port (5174 and so on) and prints it.
The backend accepts requests from any `localhost` port.

![StudyMate answering a question with sources](screenshots/chat-answer.png)

## Use StudyMate

1. Drag a text-based PDF onto the upload box (max 20 MB). Wait for the scan icon to stop.
   The document shows **Ready** with its page and chunk count.
2. Ask a question in the chat box. Use the **Chat with** dropdown to search one document
   or all documents.
3. Read the answer. The **Sources** chips under the answer give the file name and page number.
4. Delete a document with the ✕ button. This removes its PDF file, its database rows and its vectors.

### Good to know

- Each question calls the Gemini API, so you need an internet connection and a valid key.
- A free API key has a request limit per minute. A large PDF sends many embedding requests.
- Scanned PDFs without a text layer cannot be read. StudyMate shows a clear error and marks
  the document **Failed**.
- A password-protected PDF is rejected with a clear error.
- If nothing relevant is found, StudyMate answers:
  "I could not find this information in the uploaded documents." It does not call the LLM.

## Configuration

All settings live in `backend/src/main/resources/application.yml` and can be changed with
environment variables:

| Variable                         | Default                        | Meaning                              |
|----------------------------------|--------------------------------|--------------------------------------|
| `GEMINI_API_KEY`                 | (none, required)               | API key from Google AI Studio        |
| `GEMINI_CHAT_MODEL`              | `gemini-2.5-flash`             | Chat model name                      |
| `GEMINI_EMBEDDING_MODEL`         | `gemini-embedding-001`         | Embedding model name                 |
| `GEMINI_TEMPERATURE`             | `0.2`                          | Chat temperature                     |
| `STUDYMATE_STORAGE_DIR`          | `./data/uploads`               | Uploaded PDF folder                  |
| `STUDYMATE_VECTOR_STORE_FILE`    | `./data/vector-store.json`     | Saved vectors                        |
| `STUDYMATE_CHUNK_SIZE`           | `1000`                         | Characters per chunk                 |
| `STUDYMATE_CHUNK_OVERLAP`        | `200`                          | Shared characters between chunks     |
| `STUDYMATE_TOP_K`                | `5`                            | Chunks retrieved per question        |
| `STUDYMATE_SIMILARITY_THRESHOLD` | `0.6`                          | Minimum similarity score             |
| `MAX_UPLOAD_SIZE`                | `20MB`                         | Largest upload accepted              |
| `SERVER_PORT`                    | `8080`                         | Backend port                         |

Example for Windows PowerShell:

```powershell
$env:GEMINI_CHAT_MODEL = "gemini-2.5-pro"
mvn spring-boot:run
```

If you change the embedding model, delete `backend/data/vector-store.json` and upload the
documents again. Old vectors do not match a new embedding model.

## REST API

Base URL: `http://localhost:8080`

| Method | Endpoint                 | Purpose                                      |
|--------|--------------------------|----------------------------------------------|
| POST   | `/api/documents/upload`  | Upload a PDF (`multipart/form-data`, part `file`) and run the RAG pipeline |
| GET    | `/api/documents`         | List all documents, newest first             |
| GET    | `/api/documents/{id}`    | Get one document                             |
| DELETE | `/api/documents/{id}`    | Delete the PDF, its metadata and its vectors |
| POST   | `/api/chat/ask`          | Ask a question                               |

### Upload

```bat
curl -F "file=@C:\Users\me\notes.pdf" http://localhost:8080/api/documents/upload
```

`201 Created`:

```json
{
  "id": "ef3f7c2a-...",
  "filename": "notes.pdf",
  "sizeBytes": 52341,
  "pageCount": 4,
  "chunkCount": 9,
  "status": "READY",
  "errorMessage": null,
  "uploadedAt": "2026-12-12T10:15:30Z"
}
```

### Ask

```json
POST /api/chat/ask
{
  "question": "What is photosynthesis?",
  "documentId": "ef3f7c2a-..."
}
```

`documentId` is optional. Leave it out to search all documents.

`200 OK`:

```json
{
  "answer": "Photosynthesis converts light energy into chemical energy (notes.pdf, page 2).",
  "sources": [
    {
      "documentId": "ef3f7c2a-...",
      "filename": "notes.pdf",
      "pageNumber": 2,
      "snippet": "Photosynthesis is the process by which green plants...",
      "score": 0.83
    }
  ]
}
```

### Errors

Every error has the same shape:

```json
{
  "timestamp": "2026-12-12T10:16:02Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Only PDF files are accepted."
}
```

| Status | When                                                       |
|--------|------------------------------------------------------------|
| 400    | missing/empty file, wrong file type, empty question        |
| 404    | unknown document id                                        |
| 413    | file larger than `MAX_UPLOAD_SIZE`                         |
| 422    | corrupt, password-protected or image-only PDF              |
| 503    | the Gemini API key is missing or wrong, or the API failed  |

## Tests

```bat
cd studymate\backend
mvn test
```

The suite covers:

- PDF text extraction, page numbers, corrupt files, empty PDFs, password-protected PDFs
- chunk sizes, overlap behaviour, page metadata, chunk ids
- upload validation (type, size, not-a-PDF), failed extraction status
- vector ingestion metadata, similarity search mapping, vector deletion
- chat fallback without context, answer with sources, unknown document
- REST controllers for upload, list, delete and ask

## Verified on this computer

Tested on Windows 11 (Git Bash) with Spring AI 1.1.8 and the Gemini API.

| Check                                    | Result |
|------------------------------------------|--------|
| `mvn test`                               | 25 tests pass |
| `mvn package`                            | Fat jar builds, `target/studymate-backend-1.0.0.jar` |

Earlier, with the local Ollama version of the pipeline, these checks also passed:

| Check                                    | Result |
|------------------------------------------|--------|
| Upload of a 3-page text PDF              | 201, 3 pages, 3 chunks, status READY |
| PDF file and chunks saved on disk        | `data/uploads/` and `data/vector-store.json` (3 vectors) |
| Question about a fact in the PDF         | Correct answer, sources with file name and page |
| Question that the PDF cannot answer      | Fixed "could not find" answer |
| Ask with an unknown `documentId`         | 404 JSON error |
| Delete a document                        | 204, PDF file removed, its vectors removed |
| Restart the backend                      | Vector store reloaded, document still answers |
| UI in the browser                        | Upload list, question, answer and source chips shown |

The same live checks with a Gemini key were not run on this computer. Run the steps above
with your own key to confirm them.

## Troubleshooting

| Problem                                                | Fix                                                                 |
|--------------------------------------------------------|---------------------------------------------------------------------|
| `The AI model did not answer...` (503)                 | Check `GEMINI_API_KEY` and the internet connection.                 |
| `API key not valid` or `401`                           | Make a new key at <https://aistudio.google.com/app/apikey>.         |
| `429` quota error                                      | Wait a minute, or use a paid key. Free keys have a request limit.   |
| `Cannot reach the StudyMate backend`                   | Start the backend on port 8080.                                     |
| `No text could be extracted`                           | The PDF is a scan. Use a PDF with a text layer.                     |
| Port 8080 is busy                                      | Set `SERVER_PORT=8081` and change the Vite proxy target.            |
| Answers ignore a new document                          | Check the document status is **Ready** and look at the chat scope.  |
