package com.studymate.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * A chunk that was stored in the vector store. The id is the same id that
 * SimpleVectorStore uses, so a document can remove its vectors on delete.
 */
@Entity
@Table(name = "document_chunks", indexes = @Index(name = "idx_chunk_document", columnList = "documentId"))
public class DocumentChunk {

    @Id
    @Column(length = 80, nullable = false)
    private String id;

    @Column(nullable = false, length = 36)
    private String documentId;

    @Column(nullable = false)
    private int pageNumber;

    @Column(length = 2000)
    private String preview;

    public DocumentChunk() {
    }

    public DocumentChunk(String id, String documentId, int pageNumber, String preview) {
        this.id = id;
        this.documentId = documentId;
        this.pageNumber = pageNumber;
        this.preview = preview;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getPreview() {
        return preview;
    }

    public void setPreview(String preview) {
        this.preview = preview;
    }
}
