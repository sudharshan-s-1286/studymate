package com.studymate.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * One document chunk that the vector search found and the LLM used.
 * "snippet" is a short preview for the UI; "text" is the full chunk text that
 * goes to the model and is not sent back to the client.
 */
public record SourceReference(
        String documentId,
        String filename,
        int pageNumber,
        String snippet,
        double score,
        @JsonIgnore String text) {
}
