package com.studymate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.studymate.config.AppProperties;
import com.studymate.dto.DocumentResponse;
import com.studymate.exception.BadRequestException;
import com.studymate.exception.PdfProcessingException;
import com.studymate.model.DocumentChunk;
import com.studymate.model.DocumentStatus;
import com.studymate.model.PdfExtraction;
import com.studymate.model.PdfPage;
import com.studymate.model.StudyDocument;
import com.studymate.repository.DocumentChunkRepository;
import com.studymate.repository.DocumentRepository;

class DocumentServiceTest {

    @TempDir
    Path tempDir;

    private DocumentRepository documentRepository;
    private DocumentChunkRepository chunkRepository;
    private PdfProcessingService pdfProcessingService;
    private RagService ragService;
    private AppProperties properties;
    private DocumentService documentService;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.setStorageDir(tempDir.resolve("uploads").toString());
        properties.setVectorStoreFile(tempDir.resolve("vectors.json").toString());
        properties.setMaxFileSize("1MB");

        documentRepository = mock(DocumentRepository.class);
        chunkRepository = mock(DocumentChunkRepository.class);
        pdfProcessingService = mock(PdfProcessingService.class);
        ragService = mock(RagService.class);

        when(documentRepository.save(any(StudyDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        documentService = new DocumentService(documentRepository, chunkRepository, pdfProcessingService,
                new TextChunker(properties), ragService, properties);
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf",
                "%PDF-1.4 fake pdf body".getBytes());
    }

    @Test
    void rejectsNonPdfFile() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> documentService.upload(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only PDF");
        verify(documentRepository, never()).save(any());
    }

    @Test
    void rejectsFileThatIsNotReallyPdf() {
        MockMultipartFile file = new MockMultipartFile("file", "fake.pdf", "application/pdf",
                "not a pdf at all".getBytes());

        assertThatThrownBy(() -> documentService.upload(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not a valid PDF");
    }

    @Test
    void rejectsOversizedFile() {
        byte[] big = new byte[(int) (1024 * 1024 + 10)];
        big[0] = '%';
        big[1] = 'P';
        big[2] = 'D';
        big[3] = 'F';
        big[4] = '-';
        MockMultipartFile file = new MockMultipartFile("file", "big.pdf", "application/pdf", big);

        assertThatThrownBy(() -> documentService.upload(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("too large");
    }

    @Test
    void uploadStoresFileChunksAndReadyStatus() throws Exception {
        when(pdfProcessingService.extract(any()))
                .thenReturn(new PdfExtraction(2, List.of(
                        new PdfPage(1, "First page text about cells."),
                        new PdfPage(2, "Second page text about energy."))));

        DocumentResponse response = documentService.upload(pdfFile("biology.pdf"));

        assertThat(response.status()).isEqualTo(DocumentStatus.READY.name());
        assertThat(response.filename()).isEqualTo("biology.pdf");
        assertThat(response.pageCount()).isEqualTo(2);
        assertThat(response.chunkCount()).isEqualTo(2);
        verify(ragService).ingest(anyList());
        verify(chunkRepository).saveAll(anyList());

        try (var files = Files.list(properties.storagePath())) {
            assertThat(files.count()).isEqualTo(1);
        }
    }

    @Test
    void uploadMarksDocumentFailedWhenPdfIsUnreadable() {
        when(pdfProcessingService.extract(any()))
                .thenThrow(new PdfProcessingException("This file could not be read as a PDF."));

        assertThatThrownBy(() -> documentService.upload(pdfFile("broken.pdf")))
                .isInstanceOf(PdfProcessingException.class);

        verify(ragService, never()).ingest(anyList());
        verify(documentRepository, org.mockito.Mockito.atLeastOnce()).save(any(StudyDocument.class));
    }

    @Test
    void deleteRemovesVectorsDatabaseRowsAndFile() throws Exception {
        String id = "doc-1";
        StudyDocument document = new StudyDocument(id, "notes.pdf", "doc-1.pdf", 100, Instant.now());
        document.setStatus(DocumentStatus.READY);
        when(documentRepository.findById(id)).thenReturn(java.util.Optional.of(document));
        when(chunkRepository.findByDocumentId(id)).thenReturn(List.of(
                new DocumentChunk("doc-1-p1-c0", id, 1, "text"),
                new DocumentChunk("doc-1-p2-c0", id, 2, "text")));
        Files.createDirectories(properties.storagePath());
        Path stored = properties.storagePath().resolve("doc-1.pdf");
        Files.writeString(stored, "%PDF-1.4 test");

        documentService.delete(id);

        verify(ragService).deleteByDocument(List.of("doc-1-p1-c0", "doc-1-p2-c0"));
        verify(chunkRepository).deleteByDocumentId(id);
        verify(documentRepository).delete(document);
        assertThat(Files.exists(stored)).isFalse();
        verify(ragService, never()).ingest(anyList());
        verify(documentRepository, never()).save(any());
    }
}
