package br.devrafaelsoares.SpringBootAuth.domain.user;

import lombok.Getter;

@Getter
public enum UserStatus {
    PENDING_VERIFICATION("Verificação de conta pendente. Acesse seu email.");

    private final String description;

    UserStatus(String description) {
        this.description = description;
    }
}
