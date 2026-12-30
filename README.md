# DocuChat: Document Q&A Chatbot using RAG

Upload a PDF or DOCX file and ask questions about it. The backend finds the most relevant parts of the document, sends only those to a language model and shows the passages it retrieved.

## Features

- PDF and DOCX upload (up to 20 MB), with file type checks
- Overlapping chunks that prefer to break at paragraph or sentence ends
- BM25 keyword retrieval with light stemming ("skills" matches "skill")
- Source snippets with each answer, with page numbers for PDFs
- Summary questions answered from excerpts spread across the document
- Returns "Not found in the document" without calling the model when nothing matches
- Input validation, global error handling and per-IP rate limiting
- React chat interface

## Tech stack

- **Backend:** Java 21, Spring Boot, Maven, Apache PDFBox, Apache POI
- **Frontend:** React, Vite, Axios
- **LLM:** OpenRouter API (default model: `openai/gpt-4o-mini`)
- **Tests:** JUnit

## How it works

1. Text is extracted from the uploaded file and split into chunks of about 1000 characters.
2. For each question, BM25 ranks the chunks and picks the top 5.
3. Those excerpts and the question are sent to the model, which is instructed to answer only from them.
4. The answer is returned with the retrieved passages.

## API

| Method | Endpoint | Body | Description |
|---|---|---|---|
| POST | `/api/upload` | multipart field `file` | Indexes a document and returns its `documentId` |
| POST | `/api/ask` | `{"documentId": "...", "question": "..."}` | Returns an answer and its sources |

## Run locally

You need JDK 21, Node.js and an [OpenRouter API key](https://openrouter.ai/settings/keys).

**Backend** (from the project root, Windows PowerShell):

```powershell
$env:OPENROUTER_API_KEY="your-key"
.\mvnw spring-boot:run
```

On Mac or Linux:

```bash
export OPENROUTER_API_KEY="your-key"
./mvnw spring-boot:run
```

**Frontend** (in a second terminal):

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

**Tests:** `.\mvnw test` (Windows) or `./mvnw test` (Mac/Linux).

## Configuration

| Setting | Purpose |
|---|---|
| `OPENROUTER_API_KEY` | Required to get answers from the model |
| `OPENROUTER_MODEL` | Optional model override |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend addresses |
| `VITE_API_URL` | Backend API address used by the frontend |

## Limitations

- Retrieval is keyword-based, so it can miss synonyms.
- Documents are kept in memory (latest 100) and are lost on restart.
- No login or conversation memory.
- Summaries of long documents cover sampled excerpts, not the full text.
- Scanned, image-only PDFs are not supported.

## Author

Prithesh Devadiga ([GitHub](https://github.com/Prithesh18))
