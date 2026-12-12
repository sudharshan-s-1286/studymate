package com.studymate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studymate.model.DocumentChunk;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, String> {

    List<DocumentChunk> findByDocumentId(String documentId);

    void deleteByDocumentId(String documentId);
}
