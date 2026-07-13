package br.devrafaelsoares.SpringBootAuth.domain.user;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PrivilegeEnum {
    USER_READ("user:read", "Permite visualizar dados de usuários"),
    USER_CREATE("user:create", "Permite criar novos usuários"),
    USER_UPDATE("user:update", "Permite atualizar dados de usuários"),
    USER_DELETE("user:delete", "Permite excluir usuários"),

    BILLING_READ("billing:read", "Permite visualizar informações financeiras"),
    BILLING_WRITE("billing:write", "Permite alterar informações financeiras"),

    SYSTEM_SETTINGS_READ("system:settings:read", "Permite visualizar configurações do sistema"),
    SYSTEM_SETTINGS_WRITE("system:settings:write", "Permite alterar configurações do sistema"),
    AUDIT_LOG_READ("audit:log:read", "Permite visualizar logs de auditoria");

    private final String value;
    private final String description;

}
