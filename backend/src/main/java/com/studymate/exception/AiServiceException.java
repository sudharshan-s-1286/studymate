package com.studymate.exception;

/**
 * The local AI model (Ollama) could not answer, for example because it is not running.
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
