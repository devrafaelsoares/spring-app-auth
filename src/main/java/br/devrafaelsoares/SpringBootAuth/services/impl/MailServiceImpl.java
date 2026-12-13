package br.devrafaelsoares.SpringBootAuth.services.impl;

import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.security.ClientContext;
import br.devrafaelsoares.SpringBootAuth.services.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    @Async
    @Override
    public void sendConfirmationLink(User user, String link) {
        send(user, "Confirme sua conta", """
                Olá, %s.

                Para ativar sua conta, acesse o link abaixo. Ele vale por tempo limitado:

                %s

                Se você não criou esta conta, ignore este e-mail.
                """.formatted(user.getName(), link));
    }

    @Async
    @Override
    public void sendLoginCode(User user, String code) {
        send(user, "Seu código de acesso", """
                Olá, %s.

                Detectamos um acesso fora do seu padrão habitual. Para continuar, use o código:

                %s

                Ele vale por 10 minutos. Se não foi você, ignore este e-mail e troque sua senha:
                quem tentou entrar sabia a sua senha atual.
                """.formatted(user.getName(), code));
    }

    @Async
    @Override
    public void sendNewLoginAlert(User user, ClientContext ctx) {
        send(user, "Novo acesso à sua conta", """
                Olá, %s.

                Houve um novo acesso à sua conta: %s no %s, IP %s.

                Se foi você, nada a fazer. Se não foi, troque sua senha agora.
                """.formatted(user.getName(), ctx.browser(), ctx.os(), ctx.ip()));
    }

    @Async
    @Override
    public void sendBlockedLoginAlert(User user, ClientContext ctx) {
        send(user, "Bloqueamos um acesso à sua conta", """
                Olá, %s.

                Bloqueamos uma tentativa de acesso com a sua senha correta: %s no %s, IP %s.

                Se não foi você, troque sua senha agora. Se foi você, tente de novo a partir
                de um navegador ou dispositivo que você já usou antes.
                """.formatted(user.getName(), ctx.browser(), ctx.os(), ctx.ip()));
    }

    private void send(User user, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error("Falha ao enviar e-mail '{}' para o usuário {}: {}", subject, user.getId(), e.getMessage());
        }
    }

}
