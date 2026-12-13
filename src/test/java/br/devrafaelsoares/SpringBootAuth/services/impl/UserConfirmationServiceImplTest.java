package br.devrafaelsoares.SpringBootAuth.services.impl;

import java.time.Duration;
import org.mockito.Spy;
import br.devrafaelsoares.SpringBootAuth.services.UserService;
import br.devrafaelsoares.SpringBootAuth.services.MailService;
import br.devrafaelsoares.SpringBootAuth.config.ConfirmationProperties;
import br.devrafaelsoares.SpringBootAuth.common.SystemMessages;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserConfirmation;
import br.devrafaelsoares.SpringBootAuth.domain.user.Role;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.exceptions.user.UserConfirmationTokenException;
import br.devrafaelsoares.SpringBootAuth.repositories.UserConfirmationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserConfirmationService test's")
class UserConfirmationServiceImplTest {

    @InjectMocks
    private UserConfirmationServiceImpl userConfirmationService;

    @Mock
    private UserConfirmationRepository userConfirmationRepository;

    @Mock
    private UserService userService;

    @Mock
    private MailService mailService;

    @Spy
    private ConfirmationProperties confirmationProperties = new ConfirmationProperties();

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private User userTest;

    private UserConfirmation userConfirmationTest;


    @BeforeEach
    void setUp() {

        userTest = User
                .builder()
                    .id(UUID.randomUUID())
                    .name("Toby")
                    .username("toby")
                    .email("toby@email.com")
                    .roles(Set.of(Role.builder().name("ADMIN").build()))
                    .isEnabled(true)
                    .password(passwordEncoder.encode("toby"))
                .build();

        userConfirmationTest = UserConfirmation
                .builder()
                    .id(UUID.randomUUID())
                    .token(UUID.randomUUID())
                    .createdDate(LocalDateTime.now())
                    .user(userTest)
                .build();
    }

    @Test
    @DisplayName("Should return a UserConfirmation by user token")
    void UserConfirmationServiceImpl_findUserConfirmationByToken_should_return_a_UserConfirmation_by_user_token() {

        when(userConfirmationRepository.findByToken(any())).thenReturn(Optional.ofNullable(userConfirmationTest));

        UserConfirmation userConfirmationFound = userConfirmationService.findConfirmationUserByToken(userConfirmationTest.getToken());

        assertNotNull(userConfirmationFound);
        assertNotNull(userConfirmationFound.getUser());

    }

    @Test
    @DisplayName("Should throw a UserConfirmationTokenException if the token does not match any user confirmation")
    void UserConfirmationServiceImpl_findUserConfirmationByToken_should_throw_a_UserConfirmationTokenException_if_the_token_does_not_match_any_user_confirmation() {

        when(userConfirmationRepository.findByToken(any())).thenReturn(Optional.empty());

        UserConfirmationTokenException exception = assertThrows(
                UserConfirmationTokenException.class,
                () -> userConfirmationService.findConfirmationUserByToken(UUID.randomUUID())
        );

        assertEquals(UserConfirmationTokenException.class, exception.getClass());
        assertEquals(SystemMessages.INVALID_TOKEN.getMessage(), exception.getMessage());

    }

    @Test
    @DisplayName("Should return a UserConfirmation based on the created user")
    void UserConfirmationServiceImpl_saveUserConfirmation_should_return_a_UserConfirmation_based_on_the_created_user() {

        when(userConfirmationRepository.save(any(UserConfirmation.class))).thenReturn(userConfirmationTest);

        UserConfirmation confirmationUserSaved = userConfirmationService.saveConfirmationUser(userTest);

        assertNotNull(confirmationUserSaved);
        assertEquals(userConfirmationTest.getUser().getName(), confirmationUserSaved.getUser().getName());

    }

    @Test
    @DisplayName("Should delete UserConfirmation")
    void UserConfirmationServiceImpl_deleteUserConfirmation_should_delete_UserConfirmation() {

        doNothing().when(userConfirmationRepository).delete(any(UserConfirmation.class));

        assertAll(() -> userConfirmationService.deleteConfirmationUser(userConfirmationTest));

    }

    @Test
    @DisplayName("Token de confirmação vencido é recusado e a conta continua desativada")
    void expiredToken() {
        confirmationProperties.setTtl(Duration.ofHours(24));
        userConfirmationTest.setCreatedDate(LocalDateTime.now().minusHours(25));
        when(userConfirmationRepository.findByToken(userConfirmationTest.getToken()))
                .thenReturn(Optional.of(userConfirmationTest));

        assertThrows(UserConfirmationTokenException.class,
                () -> userConfirmationService.confirmAccount(userConfirmationTest.getToken().toString()));
        verify(userService, never()).updateIsEnableUser(any(), anyBoolean());
    }

    @Test
    @DisplayName("Reenvio não faz nada para conta já ativa, sem revelar se o e-mail existe")
    void resendIgnoresEnabledAccount() {
        when(userService.findOptionalUserByEmail(userTest.getEmail())).thenReturn(Optional.of(userTest));

        userConfirmationService.resendConfirmation(userTest.getEmail());

        verify(mailService, never()).sendConfirmationLink(any(), anyString());
    }

    @Test
    @DisplayName("Reenvio respeita o intervalo mínimo entre e-mails")
    void resendRespectsInterval() {
        confirmationProperties.setResendInterval(Duration.ofMinutes(1));
        userTest.setEnabled(false);
        userConfirmationTest.setCreatedDate(LocalDateTime.now().minusSeconds(10));
        when(userService.findOptionalUserByEmail(userTest.getEmail())).thenReturn(Optional.of(userTest));
        when(userConfirmationRepository.findByUser(userTest)).thenReturn(Optional.of(userConfirmationTest));

        userConfirmationService.resendConfirmation(userTest.getEmail());

        verify(mailService, never()).sendConfirmationLink(any(), anyString());
    }

}
