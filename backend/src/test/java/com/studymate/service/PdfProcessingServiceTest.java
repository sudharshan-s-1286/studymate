package com.studymate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.studymate.exception.PdfProcessingException;
import com.studymate.model.PdfExtraction;
import com.studymate.support.PdfTestFiles;

class PdfProcessingServiceTest {

    private final PdfProcessingService service = new PdfProcessingService();

    @TempDir
    Path tempDir;

    @Test
    void extractsTextFromEveryPageWithPageNumbers() throws Exception {
        Path pdf = PdfTestFiles.create(tempDir, "notes.pdf",
                List.of("Alpha page one", "Beta page two"));

        PdfExtraction extraction = service.extract(pdf.toFile());

        assertThat(extraction.pageCount()).isEqualTo(2);
        assertThat(extraction.pages()).hasSize(2);
        assertThat(extraction.pages().get(0).pageNumber()).isEqualTo(1);
        assertThat(extraction.pages().get(0).text()).contains("Alpha page one");
        assertThat(extraction.pages().get(1).pageNumber()).isEqualTo(2);
        assertThat(extraction.pages().get(1).text()).contains("Beta page two");
    }

    @Test
    void rejectsCorruptFile() throws Exception {
        Path corrupt = tempDir.resolve("corrupt.pdf");
        Files.writeString(corrupt, "%PDF-1.4 this is not really a pdf");

        assertThatThrownBy(() -> service.extract(corrupt.toFile()))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("corrupt");
    }

    @Test
    void rejectsPdfWithoutText() throws Exception {
        Path blank = PdfTestFiles.create(tempDir, "blank.pdf", List.of(""));

        assertThatThrownBy(() -> service.extract(blank.toFile()))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("No text");
    }

    @Test
    void rejectsPasswordProtectedPdf() throws Exception {
        Path locked = PdfTestFiles.createPasswordProtected(tempDir, "locked.pdf", "Secret notes");

        assertThatThrownBy(() -> service.extract(locked.toFile()))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("password protected");
    }
}
