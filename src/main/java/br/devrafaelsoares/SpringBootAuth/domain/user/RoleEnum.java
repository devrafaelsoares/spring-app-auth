package br.devrafaelsoares.SpringBootAuth.domain.user;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RoleEnum {
    SUPER_ADMIN("Administrador Geral com acesso irrestrito"),
    ADMIN("Administrador com privilégios elevados"),
    MANAGER("Gerente com permissões operacionais"),
    SUPPORT("Suporte técnico com permissão de visualização"),
    USER("Usuário padrão do sistema");

    private final String description;

}
