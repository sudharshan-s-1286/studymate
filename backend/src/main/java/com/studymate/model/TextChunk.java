package com.studymate.model;

/**
 * One piece of text that is sent to the embedding model.
 */
public record TextChunk(String id, String documentId, String filename, int pageNumber, String content) {
}
