package br.devrafaelsoares.SpringBootAuth.exceptions.auth;

public class InvalidStepUpCodeException extends RuntimeException {
    public InvalidStepUpCodeException(String message) {
        super(message);
    }
}
