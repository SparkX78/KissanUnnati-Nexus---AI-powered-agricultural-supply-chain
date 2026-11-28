package com.kisanunnati.api.semantic;

public class SemanticUnavailableException extends RuntimeException {
    public SemanticUnavailableException(String message) { super(message); }
    public SemanticUnavailableException(String message, Throwable cause) { super(message, cause); }
}
