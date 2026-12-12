package com.studymate.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.studymate.config.AppProperties;
import com.studymate.model.PdfExtraction;
import com.studymate.model.PdfPage;
import com.studymate.model.TextChunk;

/**
 * Splits page text into overlapping chunks. Chunks never cross a page border,
 * so every chunk keeps its exact page number.
 */
@Service
public class TextChunker {

    private final int chunkSize;
    private final int chunkOverlap;

    public TextChunker(AppProperties properties) {
        this.chunkSize = Math.max(200, properties.getChunkSize());
        this.chunkOverlap = Math.min(Math.max(0, properties.getChunkOverlap()), this.chunkSize / 2);
    }

    public List<TextChunk> chunk(String documentId, String filename, PdfExtraction extraction) {
        List<TextChunk> chunks = new ArrayList<>();
        for (PdfPage page : extraction.pages()) {
            String text = page.text().replaceAll("[ \\t\\x0B\\f\\r]+", " ").trim();
            int index = 0;
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + chunkSize, text.length());
                if (end < text.length()) {
                    end = findBreak(text, start, end);
                }
                String content = text.substring(start, end).trim();
                if (!content.isEmpty()) {
                    String id = documentId + "-p" + page.pageNumber() + "-c" + index++;
                    chunks.add(new TextChunk(id, documentId, filename, page.pageNumber(), content));
                }
                if (end >= text.length()) {
                    break;
                }
                start = Math.max(end - chunkOverlap, start + 1);
            }
        }
        return chunks;
    }

    /**
     * Looks for a nice place to end a chunk: a paragraph break, then a sentence
     * end, then a space. If none is found the hard limit is used.
     */
    private int findBreak(String text, int start, int hardEnd) {
        int minEnd = start + Math.max(1, (int) ((hardEnd - start) * 0.6));
        String[] delimiters = {"\n\n", ". ", "? ", "! ", "\n", " "};
        for (String delimiter : delimiters) {
            int index = text.lastIndexOf(delimiter, hardEnd - 1);
            if (index >= minEnd) {
                return index + delimiter.length();
            }
        }
        return hardEnd;
    }
}
