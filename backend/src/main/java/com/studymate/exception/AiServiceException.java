package com.studymate.exception;

/**
 * The AI model (Gemini) could not answer, for example because the API key is wrong.
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
