package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.common.SystemMessages;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserConfirmation;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserStatus;
import br.devrafaelsoares.SpringBootAuth.dtos.*;
import br.devrafaelsoares.SpringBootAuth.services.CookieService;
import br.devrafaelsoares.SpringBootAuth.services.JwtService;
import br.devrafaelsoares.SpringBootAuth.services.UserConfirmationService;
import br.devrafaelsoares.SpringBootAuth.services.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final UserConfirmationService userConfirmationService;
    private final AuthenticationManager authenticationManager;

    @PostMapping("/register")
    public ResponseEntity<HttpResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        User user = userService.registerUser(request);

        HttpResponse<RegisterResponse> registerResponseHttpResponse = HttpResponse.
                <RegisterResponse>builder()
                .data(RegisterResponse.
                        builder()
                        .id(user.getId().toString())
                        .status(UserStatus.PENDING_VERIFICATION.getDescription())
                        .email(user.getEmail())
                        .build())
                .message(SystemMessages.SUCCESS_REGISTERED.getMessage())
                .status(HttpStatus.CREATED.value())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(registerResponseHttpResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<HttpResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        User user = userService.findUserByUsername(request.getUsername());
        String token = jwtService.generateToken(user);

        cookieService.addAuthCookie(response, token);

        HttpResponse<AuthResponse> authResponseHttpResponse = HttpResponse
                .<AuthResponse>builder()
                    .data(AuthResponse
                            .builder()
                                .user(UserResponse.fromEntity(user))
                                .expiresIn(jwtService.getExpiration() / 1000)
                            .build())
                    .message(SystemMessages.USER_LOGIN_SUCCESS.getMessage())
                    .status(HttpStatus.OK.value())
                .build();

        return ResponseEntity.ok(authResponseHttpResponse);
    }

    @GetMapping("/confirm")
    public ResponseEntity<HttpResponse<?>> confirmAccount(
            @RequestParam("token") UUID token
    ) {
        UserConfirmation confirmation = userConfirmationService.findConfirmationUserByToken(token);
        User user = confirmation.getUser();

        userService.updateIsEnableUser(user, true);
        userConfirmationService.deleteConfirmationUser(confirmation);

        HttpResponse<?> httpResponse = HttpResponse.
                builder()
                    .status(HttpStatus.OK.value())
                    .message(SystemMessages.ACCOUNT_ACTIVATED_SUCCESS.getMessage())
                .build();

        return ResponseEntity.ok(httpResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<HttpResponse<?>> logout(HttpServletResponse response) {
        cookieService.removeAuthCookie(response);

        HttpResponse<?> httpResponse = HttpResponse.
                builder()
                    .status(HttpStatus.OK.value())
                    .message(SystemMessages.USER_LOGOUT_SUCCESS.getMessage())
                .build();

        return ResponseEntity.ok(httpResponse);
    }

}
