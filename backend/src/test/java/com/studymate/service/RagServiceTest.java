package com.studymate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import com.studymate.config.AppProperties;
import com.studymate.dto.SourceReference;
import com.studymate.model.TextChunk;

class RagServiceTest {

    @TempDir
    Path tempDir;

    private SimpleVectorStore vectorStore;
    private RagService ragService;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.setStorageDir(tempDir.resolve("uploads").toString());
        properties.setVectorStoreFile(tempDir.resolve("vectors.json").toString());
        properties.setTopK(4);
        properties.setSimilarityThreshold(0.3);
        vectorStore = mock(SimpleVectorStore.class);
        ragService = new RagService(vectorStore, properties);
    }

    @Test
    void ingestStoresChunkMetadataAndIds() {
        List<TextChunk> chunks = List.of(
                new TextChunk("d1-p1-c0", "d1", "notes.pdf", 1, "First chunk text"),
                new TextChunk("d1-p2-c0", "d1", "notes.pdf", 2, "Second chunk text"));

        ragService.ingest(chunks);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        List<Document> stored = captor.getValue();
        assertThat(stored).hasSize(2);
        assertThat(stored.get(0).getId()).isEqualTo("d1-p1-c0");
        assertThat(stored.get(0).getMetadata())
                .containsEntry("documentId", "d1")
                .containsEntry("filename", "notes.pdf")
                .containsEntry("pageNumber", 1);
        assertThat(stored.get(1).getText()).isEqualTo("Second chunk text");
    }

    @Test
    void retrieveMapsVectorSearchHitsToSources() {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentId", "d1");
        metadata.put("filename", "notes.pdf");
        metadata.put("pageNumber", 3);
        Document hit = Document.builder()
                .id("d1-p3-c0")
                .text("Mitochondria produce ATP for the cell. Extra detail.")
                .metadata(metadata)
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(hit));

        List<SourceReference> sources = ragService.retrieve("What produces ATP?", "d1");

        assertThat(sources).hasSize(1);
        SourceReference source = sources.get(0);
        assertThat(source.documentId()).isEqualTo("d1");
        assertThat(source.filename()).isEqualTo("notes.pdf");
        assertThat(source.pageNumber()).isEqualTo(3);
        assertThat(source.snippet()).contains("Mitochondria");
    }

    @Test
    void deleteRemovesVectors() {
        ragService.deleteByDocument(List.of("d1-p1-c0", "d1-p2-c0"));

        verify(vectorStore).delete(List.of("d1-p1-c0", "d1-p2-c0"));
        verify(vectorStore, times(1)).save(any(java.io.File.class));
    }
}
