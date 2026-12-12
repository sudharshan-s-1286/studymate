import { useEffect, useRef, useState } from 'react';

const EXAMPLES = [
  'Give me a short summary of this document.',
  'What are the main ideas?',
  'Explain the key terms in simple words.',
];

function Sources({ sources }) {
  if (!sources || sources.length === 0) return null;
  return (
    <div className="sources">
      <span className="sources-label">Sources</span>
      <ul>
        {sources.map((source, index) => (
          <li key={`${source.documentId}-${source.pageNumber}-${index}`} title={source.snippet}>
            <span className="source-file">{source.filename}</span>
            <span className="source-page">page {source.pageNumber}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Message({ message }) {
  return (
    <div className={`message ${message.role}`}>
      <div className="avatar" aria-hidden="true">
        {message.role === 'user' ? 'You' : 'SM'}
      </div>
      <div className={`bubble${message.error ? ' error' : ''}`}>
        <p>{message.text}</p>
        {message.role === 'assistant' && <Sources sources={message.sources} />}
      </div>
    </div>
  );
}

export default function ChatPanel({ documents, selectedId, onSelectDocument, messages, onAsk, loading }) {
  const [question, setQuestion] = useState('');
  const listRef = useRef(null);
  const readyDocs = documents.filter((doc) => doc.status === 'READY');
  const selectedDoc = readyDocs.find((doc) => doc.id === selectedId);

  useEffect(() => {
    if (listRef.current) {
      listRef.current.scrollTop = listRef.current.scrollHeight;
    }
  }, [messages, loading]);

  function submit(event) {
    event.preventDefault();
    const text = question.trim();
    if (!text || loading) return;
    setQuestion('');
    onAsk(text);
  }

  return (
    <section className="chat-panel">
      <header className="chat-header">
        <div>
          <h2>Chat with your documents</h2>
          <p className="muted small">Answers come only from your uploaded PDFs.</p>
        </div>
        <label className="scope">
          <span className="muted small">Chat with</span>
          <select
            value={selectedId || ''}
            onChange={(event) => onSelectDocument(event.target.value || null)}
          >
            <option value="">All documents</option>
            {readyDocs.map((doc) => (
              <option key={doc.id} value={doc.id}>
                {doc.filename}
              </option>
            ))}
          </select>
        </label>
      </header>

      <div className="messages" ref={listRef}>
        {messages.length === 0 ? (
          <div className="welcome">
            <div className="welcome-icon" aria-hidden="true">
              📚
            </div>
            <h3>Welcome to StudyMate</h3>
            <p className="muted">
              Upload a PDF, then ask a question. I will find the best passages with vector search and
              answer from them.
            </p>
            <div className="examples">
              {EXAMPLES.map((example) => (
                <button
                  key={example}
                  type="button"
                  className="example-chip"
                  disabled={loading}
                  onClick={() => onAsk(example)}
                >
                  {example}
                </button>
              ))}
            </div>
            {readyDocs.length === 0 && (
              <p className="welcome-hint small">Upload a PDF first to enable questions.</p>
            )}
          </div>
        ) : (
          messages.map((message) => <Message key={message.id} message={message} />)
        )}

        {loading && (
          <div className="message assistant">
            <div className="avatar" aria-hidden="true">
              SM
            </div>
            <div className="bubble typing">
              <span className="dot" />
              <span className="dot" />
              <span className="dot" />
              <span className="typing-text">Searching your documents…</span>
            </div>
          </div>
        )}
      </div>

      <form className="composer" onSubmit={submit}>
        <input
          type="text"
          value={question}
          placeholder={
            readyDocs.length === 0
              ? 'Upload a PDF to start asking questions'
              : selectedDoc
                ? `Ask about ${selectedDoc.filename}`
                : 'Ask a question about your documents'
          }
          onChange={(event) => setQuestion(event.target.value)}
          disabled={loading || readyDocs.length === 0}
        />
        <button type="submit" disabled={loading || !question.trim() || readyDocs.length === 0}>
          {loading ? 'Thinking…' : 'Send'}
        </button>
      </form>
    </section>
  );
}
