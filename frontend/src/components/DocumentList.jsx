function formatSize(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(value) {
  if (!value) return '';
  return new Date(value).toLocaleDateString(undefined, {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export default function DocumentList({ documents, selectedId, onSelect, onDelete, busyId }) {
  return (
    <section className="panel documents-panel">
      <div className="panel-header">
        <h2>Your documents</h2>
        <span className="muted small">{documents.length}</span>
      </div>

      {documents.length === 0 ? (
        <p className="muted empty">No documents yet. Upload a PDF to start.</p>
      ) : (
        <ul className="document-list">
          {documents.map((doc) => {
            const ready = doc.status === 'READY';
            const selected = selectedId === doc.id;
            return (
              <li
                key={doc.id}
                className={`document-item${selected ? ' selected' : ''}`}
                onClick={() => ready && onSelect(selected ? null : doc.id)}
              >
                <div className="doc-main">
                  <span className="doc-icon" aria-hidden="true">
                    PDF
                  </span>
                  <div className="doc-text">
                    <p className="doc-name" title={doc.filename}>
                      {doc.filename}
                    </p>
                    <p className="muted small">
                      {formatDate(doc.uploadedAt)} · {formatSize(doc.sizeBytes)} ·{' '}
                      {ready ? `${doc.pageCount} pages` : 'not ready'}
                    </p>
                    {doc.status === 'FAILED' && doc.errorMessage && (
                      <p className="doc-error small">{doc.errorMessage}</p>
                    )}
                  </div>
                </div>
                <div className="doc-actions">
                  <span className={`status ${doc.status.toLowerCase()}`}>
                    {doc.status === 'READY' ? 'Ready' : doc.status === 'FAILED' ? 'Failed' : 'Processing'}
                  </span>
                  <button
                    type="button"
                    className="icon-button"
                    title="Delete document"
                    disabled={busyId === doc.id}
                    onClick={(event) => {
                      event.stopPropagation();
                      onDelete(doc);
                    }}
                  >
                    {busyId === doc.id ? '…' : '✕'}
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
