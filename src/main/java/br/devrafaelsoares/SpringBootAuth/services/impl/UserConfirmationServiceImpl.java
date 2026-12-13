package br.devrafaelsoares.SpringBootAuth.services.impl;

import br.devrafaelsoares.SpringBootAuth.common.SystemMessages;
import br.devrafaelsoares.SpringBootAuth.config.ConfirmationProperties;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserConfirmation;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.exceptions.user.UserConfirmationTokenException;
import br.devrafaelsoares.SpringBootAuth.repositories.UserConfirmationRepository;
import br.devrafaelsoares.SpringBootAuth.services.UserConfirmationService;
import br.devrafaelsoares.SpringBootAuth.services.MailService;
import br.devrafaelsoares.SpringBootAuth.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserConfirmationServiceImpl implements UserConfirmationService {

    private final UserConfirmationRepository confirmationUserRepository;
    private final UserService userService;
    private final MailService mailService;
    private final ConfirmationProperties confirmationProperties;

    @Value("${app.host}")
    private String appHost;

    @Override
    public UserConfirmation findConfirmationUserByToken(
            UUID token
    ) throws UserConfirmationTokenException {

        return confirmationUserRepository.findByToken(token)
                .orElseThrow(() -> new UserConfirmationTokenException(SystemMessages.INVALID_TOKEN.getMessage()));
    }

    @Override
    public UserConfirmation saveConfirmationUser(
            User user
    ) {
        return confirmationUserRepository.save(
                UserConfirmation
                        .builder()
                            .token(UUID.randomUUID())
                            .user(user)
                        .build());
    }

    @Override
    public void deleteConfirmationUser(
            UserConfirmation confirmationUser
    ) {
        confirmationUserRepository.delete(confirmationUser);
    }
    
    @Override
    @Transactional
    public void confirmAccount(String tokenString) throws UserConfirmationTokenException {

        if (tokenString == null || tokenString.trim().isEmpty()) {
            throw new UserConfirmationTokenException(SystemMessages.INVALID_TOKEN.getMessage());
        }

        UUID token;
        try {
            token = UUID.fromString(tokenString);
        } catch (IllegalArgumentException e) {
            throw new UserConfirmationTokenException(SystemMessages.INVALID_TOKEN.getMessage());
        }

        UserConfirmation confirmation = findConfirmationUserByToken(token);
        if (isOlderThan(confirmation, confirmationProperties.getTtl())) {
            throw new UserConfirmationTokenException(SystemMessages.INVALID_TOKEN.getMessage());
        }
        User user = confirmation.getUser();
        
        userService.updateIsEnableUser(user, true);
        deleteConfirmationUser(confirmation);
    }

    @Override
    @Transactional
    public void sendConfirmation(User user) {
        UserConfirmation confirmation = confirmationUserRepository.findByUser(user)
                .orElseGet(() -> UserConfirmation.builder().user(user).build());
        confirmation.setToken(UUID.randomUUID());
        confirmation.setCreatedDate(LocalDateTime.now());
        confirmationUserRepository.save(confirmation);

        mailService.sendConfirmationLink(user, appHost + "/api/v1/auth/confirm?token=" + confirmation.getToken());
    }

    @Override
    @Transactional
    public void resendConfirmation(String email) {
        userService.findOptionalUserByEmail(email.trim())
                .filter(user -> !user.isEnabled())
                .filter(user -> confirmationUserRepository.findByUser(user)
                        .map(existing -> isOlderThan(existing, confirmationProperties.getResendInterval()))
                        .orElse(true))
                .ifPresent(this::sendConfirmation);
    }

    private static boolean isOlderThan(UserConfirmation confirmation, Duration age) {
        return confirmation.getCreatedDate() == null
                || confirmation.getCreatedDate().plus(age).isBefore(LocalDateTime.now());
    }

}
