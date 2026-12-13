package br.devrafaelsoares.SpringBootAuth.exceptions.auth;

public class InvalidSessionException extends RuntimeException {
    public InvalidSessionException(String message) {
        super(message);
    }
}
