package br.devrafaelsoares.SpringBootAuth.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SystemMessages {
    USER_NOT_FOUND("Usuário não encontrado."),
    USER_EXISTS("O email ou nome de usuário informado já estão em uso."),
    INVALID_CREDENTIALS("Credenciais inválidas."),
    INVALID_TOKEN("Token inválido ou expirado."),
    ACCESS_DENIED("Acesso negado. Você não tem permissão para executar esta ação."),
    USER_REGISTERED_SUCCESS("Usuário registrado com sucesso. Verifique seu e-mail para ativar a conta."),
    USER_LOGIN_SUCCESS("Autenticação realizada com sucesso."),
    USER_LOGOUT_SUCCESS("Sessão encerrada com sucesso."),
    ACCOUNT_ACTIVATED_SUCCESS("Conta ativada com sucesso."),
    SUCCESS_REGISTERED("Usuário registrado com sucesso."),
    ERROR_VALIDATION("Ocorreu um erro de validação"),
    USER_ALREADY_EXISTS("Nome de usuário já está em uso"),
    ACCOUNT_DISABLED("Conta não ativada. Verifique seu e-mail."),
    MISSING_BODY("Corpo da requisição ausente ou mal formatado"),
    EMAIL_ALREADY_EXISTS("Email já está em uso"),
    ROLE_NOT_FOUND("Permissão informada não existe"),
    UNAUTHORIZED("Acesso não autorizado."),
    INTERNAL_ERROR("Erro interno do servidor"),
    LOGIN_CHALLENGE_SENT("Acesso fora do seu padrão habitual. Enviamos um código para o seu e-mail."),
    INVALID_LOGIN_CODE("Código inválido ou expirado."),
    SESSION_REFRESHED("Sessão renovada com sucesso."),
    SESSION_EXPIRED("Sessão expirada. Faça login novamente."),
    CONFIRMATION_RESENT("Se o e-mail estiver cadastrado e pendente de confirmação, enviaremos um novo link."),
    TOO_MANY_LOGIN_ATTEMPTS("Muitas tentativas de acesso. Tente novamente em alguns minutos.");

    private final String message;
}
