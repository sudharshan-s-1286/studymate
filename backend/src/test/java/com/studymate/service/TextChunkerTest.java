package com.studymate.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.studymate.config.AppProperties;
import com.studymate.model.PdfExtraction;
import com.studymate.model.PdfPage;
import com.studymate.model.TextChunk;

class TextChunkerTest {

    private TextChunker chunker(int size, int overlap) {
        AppProperties properties = new AppProperties();
        properties.setChunkSize(size);
        properties.setChunkOverlap(overlap);
        return new TextChunker(properties);
    }

    @Test
    void splitsLongTextIntoBoundedChunks() {
        String sentence = "Photosynthesis converts light energy into chemical energy in plants. ";
        String pageText = sentence.repeat(30);
        PdfExtraction extraction = new PdfExtraction(1, List.of(new PdfPage(1, pageText)));

        List<TextChunk> chunks = chunker(300, 60).chunk("doc-1", "bio.pdf", extraction);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.content().length()).isLessThanOrEqualTo(300);
            assertThat(chunk.content()).isNotBlank();
            assertThat(chunk.documentId()).isEqualTo("doc-1");
            assertThat(chunk.filename()).isEqualTo("bio.pdf");
            assertThat(chunk.pageNumber()).isEqualTo(1);
        });
        assertThat(chunks.stream().map(TextChunk::id).distinct().count()).isEqualTo(chunks.size());
    }

    @Test
    void keepsPageMetadataAndShortTextInOneChunk() {
        PdfExtraction extraction = new PdfExtraction(2, List.of(
                new PdfPage(1, "Short page one."),
                new PdfPage(2, "Short page two.")));

        List<TextChunk> chunks = chunker(1000, 200).chunk("doc-2", "two.pdf", extraction);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0).pageNumber()).isEqualTo(1);
        assertThat(chunks.get(1).pageNumber()).isEqualTo(2);
        assertThat(chunks.get(1).id()).isEqualTo("doc-2-p2-c0");
    }

    @Test
    void skipsEmptyPages() {
        PdfExtraction extraction = new PdfExtraction(2, List.of(new PdfPage(1, "   ")));

        assertThat(chunker(500, 50).chunk("doc-3", "x.pdf", extraction)).isEmpty();
    }
}
