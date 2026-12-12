package com.studymate.exception;

/**
 * The PDF could not be read, for example a corrupt, empty or locked file.
 */
public class PdfProcessingException extends RuntimeException {

    public PdfProcessingException(String message) {
        super(message);
    }

    public PdfProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
