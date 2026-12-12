package com.studymate.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.studymate.config.AppProperties;
import com.studymate.dto.DocumentResponse;
import com.studymate.exception.BadRequestException;
import com.studymate.exception.DocumentNotFoundException;
import com.studymate.exception.PdfProcessingException;
import com.studymate.model.DocumentChunk;
import com.studymate.model.DocumentStatus;
import com.studymate.model.PdfExtraction;
import com.studymate.model.StudyDocument;
import com.studymate.model.TextChunk;
import com.studymate.repository.DocumentChunkRepository;
import com.studymate.repository.DocumentRepository;

/**
 * Upload, list, read and delete documents. An upload runs the full RAG
 * ingestion pipeline before it returns.
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final PdfProcessingService pdfProcessingService;
    private final TextChunker textChunker;
    private final RagService ragService;
    private final AppProperties properties;

    public DocumentService(DocumentRepository documentRepository,
                           DocumentChunkRepository chunkRepository,
                           PdfProcessingService pdfProcessingService,
                           TextChunker textChunker,
                           RagService ragService,
                           AppProperties properties) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.pdfProcessingService = pdfProcessingService;
        this.textChunker = textChunker;
        this.ragService = ragService;
        this.properties = properties;
    }

    public DocumentResponse upload(MultipartFile file) {
        validate(file);

        String originalName = cleanFilename(file.getOriginalFilename());
        String documentId = UUID.randomUUID().toString();
        String storedFilename = documentId + ".pdf";

        Path storageDir = properties.storagePath();
        Path target = storageDir.resolve(storedFilename);
        try {
            Files.createDirectories(storageDir);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new PdfProcessingException("The file could not be saved: " + ex.getMessage(), ex);
        }

        StudyDocument document = new StudyDocument(
                documentId, originalName, storedFilename, file.getSize(), Instant.now());
        document.setStatus(DocumentStatus.PROCESSING);
        documentRepository.save(document);

        try {
            PdfExtraction extraction = pdfProcessingService.extract(target.toFile());
            List<TextChunk> chunks = textChunker.chunk(documentId, originalName, extraction);
            if (chunks.isEmpty()) {
                throw new PdfProcessingException("No readable text was found in this PDF.");
            }

            ragService.ingest(chunks);
            saveChunkRecords(chunks);

            document.setPageCount(extraction.pageCount());
            document.setChunkCount(chunks.size());
            document.setStatus(DocumentStatus.READY);
            document.setErrorMessage(null);
            return DocumentResponse.from(documentRepository.save(document));
        } catch (RuntimeException ex) {
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(shortMessage(ex.getMessage()));
            documentRepository.save(document);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> findAll() {
        return documentRepository.findAllByOrderByUploadedAtDesc().stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse findById(String id) {
        return DocumentResponse.from(getDocument(id));
    }

    /**
     * Removes the PDF file, the vectors and the database rows.
     */
    @Transactional
    public void delete(String id) {
        StudyDocument document = getDocument(id);

        List<String> chunkIds = chunkRepository.findByDocumentId(id).stream()
                .map(DocumentChunk::getId)
                .toList();
        ragService.deleteByDocument(chunkIds);
        chunkRepository.deleteByDocumentId(id);
        documentRepository.delete(document);

        Path file = properties.storagePath().resolve(document.getStoredFilename());
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("Could not delete file {}: {}", file, ex.getMessage());
        }
    }

    public StudyDocument getDocument(String id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found: " + id));
    }

    private void saveChunkRecords(List<TextChunk> chunks) {
        List<DocumentChunk> records = chunks.stream()
                .map(chunk -> new DocumentChunk(
                        chunk.id(),
                        chunk.documentId(),
                        chunk.pageNumber(),
                        chunk.content().length() <= 2000
                                ? chunk.content()
                                : chunk.content().substring(0, 2000)))
                .toList();
        chunkRepository.saveAll(records);
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a PDF file to upload.");
        }
        if (file.getSize() > properties.maxFileSizeBytes()) {
            throw new BadRequestException("The file is too large. The maximum size is "
                    + properties.getMaxFileSize() + ".");
        }
        String name = cleanFilename(file.getOriginalFilename());
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BadRequestException("Only PDF files are accepted.");
        }
        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new BadRequestException("Only PDF files are accepted.");
        }
        try (java.io.InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(5);
            if (header.length < 5
                    || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F'
                    || header[4] != '-') {
                throw new BadRequestException("This file is not a valid PDF.");
            }
        } catch (IOException ex) {
            throw new BadRequestException("The file could not be read: " + ex.getMessage());
        }
    }

    private String cleanFilename(String name) {
        if (name == null || name.isBlank()) {
            return "document.pdf";
        }
        String base = name.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        base = base.replaceAll("[\\r\\n\\t]", "").trim();
        return base.isEmpty() ? "document.pdf" : base;
    }

    private String shortMessage(String message) {
        if (message == null) {
            return "Processing failed.";
        }
        return message.length() <= 900 ? message : message.substring(0, 900);
    }
}
