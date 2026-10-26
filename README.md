# RAG Chatbot — Document-Based AI Question Answering System

A Retrieval-Augmented Generation (RAG) chatbot that allows users to upload documents and ask questions about their content. The application retrieves relevant information from uploaded documents and uses an AI language model to generate context-aware answers.

## Features

- **Document Upload:** Upload supported documents for processing.
- **Text Extraction:** Extract text from documents for further processing.
- **Document Chunking:** Split extracted text into smaller chunks for retrieval.
- **Semantic Retrieval:** Retrieve relevant document content using embeddings.
- **AI-Powered Question Answering:** Generate answers using retrieved context and an AI language model.
- **REST API:** Communicate between the React frontend and Spring Boot backend.
- **Health Check:** Check backend availability through a health endpoint.

## Technology Stack

### Frontend
- React
- JavaScript
- HTML5
- CSS3

### Backend
- Java
- Spring Boot
- Maven
- REST APIs

### AI and Document Processing
- LangChain4j
- OpenRouter API
- GPT-4o-mini
- Apache PDFBox for PDF processing
- Apache POI for supported Office documents
- Embeddings and an in-memory embedding store

## System Architecture

1. The user uploads a document through the React frontend.
2. The Spring Boot backend extracts text from the uploaded document.
3. The extracted text is split into smaller chunks.
4. Embeddings are generated and stored for retrieval.
5. The user submits a question about the document.
6. The backend retrieves relevant chunks and supplies them as context to the AI model.
7. The model generates an answer based on the retrieved information, which is returned to the frontend.

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/upload` | Upload and process a document |
| POST | `/api/ask` | Ask a question about document content |
| GET | `/api/health` | Check backend health |

## Project Structure

The project uses separate frontend and backend applications.

```text
rag-chatbot/
├── src/
│   └── main/
│       ├── java/
│       └── resources/
├── pom.xml
└── ...

rag-chatbot-frontend/
├── src/
├── public/
├── package.json
└── ...
```

*Note: This is an illustrative structure. Update it to match your actual folders and files.*

## Getting Started

### Prerequisites

- Java Development Kit (JDK)
- Maven
- Node.js and npm
- An OpenRouter API key

### 1. Clone the repositories

Clone your backend and frontend repositories, or open your existing project folders.

### 2. Configure the backend

Configure your OpenRouter API key using an environment variable or your application's configuration. Do not commit API keys or other secrets to GitHub.

### 3. Start the Spring Boot backend

From the backend project directory, run:

```bash
mvn spring-boot:run
```

Use the port configured in your Spring Boot application.

### 4. Start the React frontend

From the frontend directory, run:

```bash
npm install
npm run dev
```

If your project uses a different frontend setup, follow the scripts defined in `package.json`.

### 5. Use the application

Open the local URL displayed by your frontend development server, upload a supported document, and ask questions about its content.

## Current Storage Approach

The project uses an in-memory embedding store. Unless persistence has been implemented separately, stored embeddings may be lost when the backend restarts. Uploaded files and their processing lifecycle depend on your implementation.

## Future Enhancements

- Persistent vector database integration
- Conversation history and multi-turn chat
- User authentication and document-level access control
- Support for additional document formats
- Source citations and retrieved-text previews
- Cloud deployment and persistent document storage

## Security

- Keep API keys outside source control.
- Validate uploaded file types and sizes.
- Restrict access to uploaded documents where necessary.
- Avoid exposing sensitive document content in application logs.

## Author

Prithesh Devadiga
