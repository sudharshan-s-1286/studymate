import { useCallback, useEffect, useState } from 'react';
import { askQuestion, deleteDocument, errorMessage, fetchDocuments, uploadDocument } from './api.js';
import DocumentUpload from './components/DocumentUpload.jsx';
import DocumentList from './components/DocumentList.jsx';
import ChatPanel from './components/ChatPanel.jsx';

let messageId = 0;
function nextId() {
  messageId += 1;
  return messageId;
}

export default function App() {
  const [documents, setDocuments] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [chatLoading, setChatLoading] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [error, setError] = useState(null);

  const loadDocuments = useCallback(async () => {
    try {
      const data = await fetchDocuments();
      setDocuments(data);
      return data;
    } catch (err) {
      setError(errorMessage(err));
      return [];
    }
  }, []);

  useEffect(() => {
    loadDocuments();
  }, [loadDocuments]);

  async function handleUpload(file, onProgress) {
    setError(null);
    await uploadDocument(file, onProgress);
    await loadDocuments();
  }

  async function handleDelete(doc) {
    const ok = window.confirm(
      `Delete "${doc.filename}"? Its vectors will be removed from the vector store.`
    );
    if (!ok) return;

    setDeletingId(doc.id);
    try {
      await deleteDocument(doc.id);
      if (selectedId === doc.id) setSelectedId(null);
      await loadDocuments();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setDeletingId(null);
    }
  }

  async function handleAsk(text) {
    setError(null);
    setMessages((current) => [...current, { id: nextId(), role: 'user', text }]);
    setChatLoading(true);
    try {
      const data = await askQuestion(text, selectedId);
      setMessages((current) => [
        ...current,
        { id: nextId(), role: 'assistant', text: data.answer, sources: data.sources || [] },
      ]);
    } catch (err) {
      setMessages((current) => [
        ...current,
        { id: nextId(), role: 'assistant', text: errorMessage(err), error: true },
      ]);
    } finally {
      setChatLoading(false);
    }
  }

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <div className="logo" aria-hidden="true">
            SM
          </div>
          <div>
            <h1>StudyMate</h1>
            <p>Chat with your PDFs</p>
          </div>
        </div>

        <DocumentUpload onUpload={handleUpload} />

        <DocumentList
          documents={documents}
          selectedId={selectedId}
          onSelect={setSelectedId}
          onDelete={handleDelete}
          busyId={deletingId}
        />

        <div className="sidebar-footer">
          <p className="muted small">
            Runs locally with Ollama, Spring Boot and H2. Your files stay on this computer.
          </p>
        </div>
      </aside>

      <main className="main">
        {error && (
          <div className="banner error">
            <span>{error}</span>
            <button type="button" onClick={() => setError(null)}>
              Dismiss
            </button>
          </div>
        )}
        <ChatPanel
          documents={documents}
          selectedId={selectedId}
          onSelectDocument={setSelectedId}
          messages={messages}
          onAsk={handleAsk}
          loading={chatLoading}
        />
      </main>
    </div>
  );
}
