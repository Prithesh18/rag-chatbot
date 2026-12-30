# RAG Chatbot (backend)

Upload a PDF/DOCX, then ask questions. Only the most relevant parts of the document are sent to the LLM.

## How it works
1. **Upload** `POST /api/upload` — text is extracted per page (PDFBox / Apache POI), split into ~1000-char
   overlapping chunks, and stored under a new `documentId`.
2. **Ask** `POST /api/ask {documentId, question}` — the top 5 chunks are found with BM25 ranking, sent to the
   LLM (OpenRouter) with a system prompt that forbids answering from outside the excerpts, and returned together
   with the **sources** (page + snippet) that were used.
3. If no chunk shares any term with the question, the LLM is not called and "Not found in the document" is returned.

## Run
```
set OPENROUTER_API_KEY=sk-or-...        (Windows)   |   export OPENROUTER_API_KEY=sk-or-...   (Mac/Linux)
mvnw spring-boot:run
mvnw test
```
Config lives in `application.properties` (model, chunk size, top-k, CORS origins, rate limit).

## Known limits / next steps
- Retrieval is keyword-based (BM25), so it misses paraphrases ("car" vs "automobile"). Next step: embeddings + pgvector
  behind the same `retrieve(...)` method.
- Documents are kept in memory (last 100) and lost on restart. Next step: PostgreSQL.
- No login yet; rate limiting is per IP. Next step: Spring Security + JWT.
- Scanned (image-only) PDFs need OCR.

## Frontend (React)
Run from the frontend folder: npm install, then npm run dev. Open http://localhost:5173
