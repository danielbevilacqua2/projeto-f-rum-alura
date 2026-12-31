package br.com.bevilacqua.hotelalura.infra.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
