package com.studymate.exception;

/**
 * The request is not valid, for example a missing file or an empty question.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
