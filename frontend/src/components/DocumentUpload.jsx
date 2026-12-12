import { useRef, useState } from 'react';

const MAX_SIZE_MB = 20;

export default function DocumentUpload({ onUpload }) {
  const inputRef = useRef(null);
  const [dragging, setDragging] = useState(false);
  const [busy, setBusy] = useState(false);
  const [progress, setProgress] = useState(0);
  const [message, setMessage] = useState(null);

  async function handleFile(file) {
    if (!file) return;
    setMessage(null);

    if (!file.name.toLowerCase().endsWith('.pdf')) {
      setMessage({ type: 'error', text: 'Please choose a PDF file.' });
      return;
    }
    if (file.size > MAX_SIZE_MB * 1024 * 1024) {
      setMessage({ type: 'error', text: `The file is larger than ${MAX_SIZE_MB} MB.` });
      return;
    }

    setBusy(true);
    setProgress(0);
    try {
      await onUpload(file, setProgress);
      setMessage({ type: 'success', text: `${file.name} was processed.` });
    } catch (error) {
      setMessage({
        type: 'error',
        text: error?.response?.data?.message || 'The upload failed. Please try again.',
      });
    } finally {
      setBusy(false);
      setProgress(0);
      if (inputRef.current) inputRef.current.value = '';
    }
  }

  function handleDrop(event) {
    event.preventDefault();
    setDragging(false);
    handleFile(event.dataTransfer.files?.[0]);
  }

  return (
    <section className="panel">
      <div className="panel-header">
        <h2>Upload a PDF</h2>
        <span className="muted small">Max {MAX_SIZE_MB} MB</span>
      </div>

      <div
        className={`dropzone${dragging ? ' dragging' : ''}${busy ? ' busy' : ''}`}
        onClick={() => !busy && inputRef.current?.click()}
        onDragOver={(event) => {
          event.preventDefault();
          setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={handleDrop}
        role="button"
        tabIndex={0}
        onKeyDown={(event) => {
          if (event.key === 'Enter' || event.key === ' ') inputRef.current?.click();
        }}
      >
        <svg viewBox="0 0 24 24" width="28" height="28" aria-hidden="true">
          <path
            d="M12 16V4m0 0L8 8m4-4 4 4M4 16v3a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-3"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
        <p className="dropzone-title">
          {busy ? 'Processing your PDF…' : 'Drop a PDF here or click to browse'}
        </p>
        <p className="muted small">
          {busy ? 'Text extraction and embeddings take a moment.' : 'The text is split and indexed for chat.'}
        </p>
        {busy && (
          <div className="progress">
            <div className="progress-bar" style={{ width: `${Math.max(progress, 8)}%` }} />
          </div>
        )}
        <input
          ref={inputRef}
          type="file"
          accept="application/pdf,.pdf"
          hidden
          onChange={(event) => handleFile(event.target.files?.[0])}
        />
      </div>

      {message && <p className={`notice ${message.type}`}>{message.text}</p>}
    </section>
  );
}
