import { useEffect, useRef, useState } from "react";
import axios from "axios";
import "./App.css";

const API = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";

// Turn any axios error into a message a user can understand.
function errorMessage(error) {
  if (error.response?.data?.detail) return error.response.data.detail;
  if (error.code === "ERR_NETWORK") return "Cannot reach the server. Is the backend running?";
  return "Something went wrong. Please try again.";
}

function Sources({ sources }) {
  if (!sources?.length) return null;
  return (
    <details className="sources">
      <summary>{sources.length} source{sources.length > 1 ? "s" : ""}</summary>
      <ul>
        {sources.map((s) => (
          <li key={s.chunkIndex}>
            <strong>{s.page ? `Page ${s.page}` : `Section ${s.chunkIndex + 1}`}</strong>
            {s.score > 0 && <span className="score"> · relevance {s.score}</span>}
            <p>{s.snippet}</p>
          </li>
        ))}
      </ul>
    </details>
  );
}

function App() {
  const [file, setFile] = useState(null);
  const [doc, setDoc] = useState(null); // { documentId, fileName, chunks }
  const [question, setQuestion] = useState("");
  const [messages, setMessages] = useState([]); // { role, text, sources?, error? }
  const [uploadStatus, setUploadStatus] = useState({ type: "", text: "" });
  const [uploading, setUploading] = useState(false);
  const [asking, setAsking] = useState(false);
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, asking]);

  const uploadFile = async () => {
    if (!file) {
      setUploadStatus({ type: "error", text: "Please choose a PDF or DOCX file first." });
      return;
    }
    const formData = new FormData();
    formData.append("file", file);

    setUploading(true);
    setUploadStatus({ type: "", text: "" });
    try {
      const { data } = await axios.post(`${API}/upload`, formData);
      setDoc(data);
      setMessages([]); // new document, new conversation
      setUploadStatus({
        type: "ok",
        text: `Ready: ${data.fileName} (${data.chunks} sections indexed)`,
      });
    } catch (error) {
      setUploadStatus({ type: "error", text: errorMessage(error) });
    } finally {
      setUploading(false);
    }
  };

  const askQuestion = async () => {
    const q = question.trim();
    if (!q || !doc || asking) return;

    setMessages((m) => [...m, { role: "user", text: q }]);
    setQuestion("");
    setAsking(true);
    try {
      const { data } = await axios.post(`${API}/ask`, { documentId: doc.documentId, question: q });
      setMessages((m) => [...m, { role: "bot", text: data.answer, sources: data.sources }]);
    } catch (error) {
      setMessages((m) => [...m, { role: "bot", text: errorMessage(error), error: true }]);
    } finally {
      setAsking(false);
    }
  };

  const onKeyDown = (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      askQuestion();
    }
  };

  return (
    <div className="container">
      <h1>AI Document RAG Chatbot</h1>
      <p className="subtitle">Upload a PDF or DOCX document and ask questions about it.</p>

      <div className="card">
        <input
          type="file"
          accept=".pdf,.docx"
          onChange={(e) => {
            setFile(e.target.files[0] ?? null);
            setUploadStatus({ type: "", text: "" });
          }}
        />
        <button onClick={uploadFile} disabled={uploading || !file}>
          {uploading ? "Uploading..." : "Upload Document"}
        </button>
        {uploadStatus.text && <p className={`status ${uploadStatus.type}`}>{uploadStatus.text}</p>}
      </div>

      <div className="card chat">
        <div className="messages">
          {messages.length === 0 && (
            <p className="placeholder">
              {doc ? "Ask your first question below." : "Upload a document to start chatting."}
            </p>
          )}
          {messages.map((m, i) => (
            <div key={i} className={`bubble ${m.role} ${m.error ? "error" : ""}`}>
              <div className="text">{m.text}</div>
              <Sources sources={m.sources} />
            </div>
          ))}
          {asking && <div className="bubble bot typing">Thinking...</div>}
          <div ref={bottomRef} />
        </div>

        <div className="composer">
          <textarea
            rows="2"
            placeholder={doc ? "Ask a question (Enter to send, Shift+Enter for a new line)" : "Upload a document first"}
            value={question}
            disabled={!doc}
            maxLength={1000}
            onChange={(e) => setQuestion(e.target.value)}
            onKeyDown={onKeyDown}
          />
          <button onClick={askQuestion} disabled={!doc || asking || !question.trim()}>
            {asking ? "..." : "Ask"}
          </button>
        </div>
      </div>
    </div>
  );
}

export default App;
