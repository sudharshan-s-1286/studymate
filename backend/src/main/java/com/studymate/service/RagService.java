package com.studymate.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import com.studymate.config.AppProperties;
import com.studymate.dto.SourceReference;
import com.studymate.model.TextChunk;

/**
 * The RAG core: stores chunk embeddings in SimpleVectorStore and retrieves the
 * most similar chunks for a question.
 */
@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    static final String META_DOCUMENT_ID = "documentId";
    static final String META_FILENAME = "filename";
    static final String META_PAGE = "pageNumber";
    static final String META_CHUNK_INDEX = "chunkIndex";

    private final SimpleVectorStore vectorStore;
    private final AppProperties properties;

    public RagService(SimpleVectorStore vectorStore, AppProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    /**
     * Embeds every chunk with the Gemini embedding model and adds it to the vector store.
     */
    public void ingest(List<TextChunk> chunks) {
        if (chunks.isEmpty()) {
            return;
        }
        List<Document> documents = new ArrayList<>();
        int index = 0;
        for (TextChunk chunk : chunks) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put(META_DOCUMENT_ID, chunk.documentId());
            metadata.put(META_FILENAME, chunk.filename());
            metadata.put(META_PAGE, chunk.pageNumber());
            metadata.put(META_CHUNK_INDEX, index++);
            documents.add(Document.builder()
                    .id(chunk.id())
                    .text(chunk.content())
                    .metadata(metadata)
                    .build());
        }
        vectorStore.add(documents);
        persist();
        log.info("Stored {} chunks for document {}", documents.size(), chunks.get(0).documentId());
    }

    /**
     * Vector similarity search. When documentId is set, only that document is searched.
     */
    public List<SourceReference> retrieve(String question, String documentId) {
        SearchRequest.Builder request = SearchRequest.builder()
                .query(question)
                .topK(properties.getTopK())
                .similarityThreshold(properties.getSimilarityThreshold());

        if (documentId != null && !documentId.isBlank()) {
            request.filterExpression(new FilterExpressionBuilder().eq(META_DOCUMENT_ID, documentId).build());
        }

        List<Document> documents = vectorStore.similaritySearch(request.build());
        if (documents == null) {
            return List.of();
        }

        List<SourceReference> sources = new ArrayList<>();
        for (Document document : documents) {
            Map<String, Object> metadata = document.getMetadata();
            String text = clean(document.getText());
            sources.add(new SourceReference(
                    asString(metadata.get(META_DOCUMENT_ID)),
                    asString(metadata.get(META_FILENAME)),
                    asInt(metadata.get(META_PAGE)),
                    snippet(text),
                    round(document.getScore()),
                    text));
        }
        return sources;
    }

    /**
     * Removes all vectors that belong to a document.
     */
    public void deleteByDocument(List<String> chunkIds) {
        if (chunkIds.isEmpty()) {
            return;
        }
        vectorStore.delete(chunkIds);
        persist();
    }

    public void persist() {
        File file = properties.vectorStorePath().toFile();
        try {
            Path parent = file.toPath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            vectorStore.save(file);
        } catch (IOException ex) {
            log.warn("Could not save the vector store: {}", ex.getMessage());
        }
    }

    private String clean(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ").trim();
    }

    private String snippet(String cleanText) {
        return cleanText.length() <= 300 ? cleanText : cleanText.substring(0, 300) + "...";
    }

    private String asString(Object value) {
        return value == null ? "" : value.toString();
    }

    private int asInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private double round(Double score) {
        if (score == null) {
            return 0.0;
        }
        return Math.round(score * 10000.0) / 10000.0;
    }
}
