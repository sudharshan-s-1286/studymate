package com.studymate.dto;

/**
 * A chat question. documentId is optional: null means "search all documents".
 */
public record ChatRequest(String question, String documentId) {
}
