package br.devrafaelsoares.SpringBootAuth.services.impl;

import br.devrafaelsoares.SpringBootAuth.common.SystemMessages;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserConfirmation;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.exceptions.user.UserConfirmationTokenException;
import br.devrafaelsoares.SpringBootAuth.repositories.UserConfirmationRepository;
import br.devrafaelsoares.SpringBootAuth.services.UserConfirmationService;
import br.devrafaelsoares.SpringBootAuth.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserConfirmationServiceImpl implements UserConfirmationService {

    private final UserConfirmationRepository confirmationUserRepository;
    private final UserService userService;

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
    @org.springframework.transaction.annotation.Transactional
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
        User user = confirmation.getUser();
        
        userService.updateIsEnableUser(user, true);
        deleteConfirmationUser(confirmation);
    }

}
