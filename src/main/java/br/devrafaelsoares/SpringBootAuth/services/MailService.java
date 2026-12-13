package br.devrafaelsoares.SpringBootAuth.services;

import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.security.ClientContext;

public interface MailService {

    void sendLoginCode(User user, String code);

    void sendNewLoginAlert(User user, ClientContext ctx);

    void sendBlockedLoginAlert(User user, ClientContext ctx);

}
