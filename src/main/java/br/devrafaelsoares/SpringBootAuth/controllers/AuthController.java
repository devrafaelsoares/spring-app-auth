package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.common.SystemMessages;
import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt;
import br.devrafaelsoares.SpringBootAuth.exceptions.auth.InvalidSessionException;
import br.devrafaelsoares.SpringBootAuth.exceptions.auth.InvalidStepUpCodeException;
import br.devrafaelsoares.SpringBootAuth.exceptions.auth.TooManyLoginAttemptsException;
import br.devrafaelsoares.SpringBootAuth.security.ClientContext;
import br.devrafaelsoares.SpringBootAuth.security.ClientContextResolver;
import br.devrafaelsoares.SpringBootAuth.security.LoginVelocity;
import br.devrafaelsoares.SpringBootAuth.security.RiskEngine;
import br.devrafaelsoares.SpringBootAuth.security.StepUpChallenges;
import br.devrafaelsoares.SpringBootAuth.security.TokenStore;
import br.devrafaelsoares.SpringBootAuth.services.MailService;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.domain.user.UserStatus;
import br.devrafaelsoares.SpringBootAuth.dtos.*;
import br.devrafaelsoares.SpringBootAuth.services.CookieService;
import br.devrafaelsoares.SpringBootAuth.services.JwtService;
import br.devrafaelsoares.SpringBootAuth.services.UserConfirmationService;
import br.devrafaelsoares.SpringBootAuth.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final UserConfirmationService userConfirmationService;
    private final AuthenticationManager authenticationManager;
    private final ClientContextResolver clientContextResolver;
    private final LoginVelocity loginVelocity;
    private final RiskEngine riskEngine;
    private final StepUpChallenges stepUpChallenges;
    private final MailService mailService;
    private final TokenStore tokenStore;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();


    @PostMapping("/register")
    public ResponseEntity<HttpResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        User user = userService.registerUser(request);
        userConfirmationService.sendConfirmation(user);
        riskEngine.record(user, clientContextResolver.resolve(httpRequest), LoginAttempt.Outcome.REGISTERED, null, null);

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
    public ResponseEntity<HttpResponse<?>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        ClientContext ctx = clientContextResolver.resolve(httpRequest);
        LoginVelocity.Snapshot velocity = loginVelocity.snapshot(request.getUsername(), ctx);
        loginVelocity.recordAttempt();

        if (riskEngine.blocksNetwork(ctx, velocity)) {
            throw new TooManyLoginAttemptsException(SystemMessages.TOO_MANY_LOGIN_ATTEMPTS.getMessage());
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            loginVelocity.recordFailure(request.getUsername(), ctx);
            throw e;
        }

        User user = userService.findUserByUsername(request.getUsername());
        RiskEngine.Assessment risk = riskEngine.assess(user, ctx, velocity);
        log.info("Risco do login de {}: {} -> {} {}", user.getId(), risk.score(), risk.decision(), risk.reasons());

        return switch (risk.decision()) {
            case ALLOW -> completeLogin(user, ctx, risk, LoginAttempt.Outcome.ALLOWED, response);
            case ALLOW_NOTIFY -> {
                mailService.sendNewLoginAlert(user, ctx);
                yield completeLogin(user, ctx, risk, LoginAttempt.Outcome.NOTIFIED, response);
            }
            case STEP_UP -> challenge(user, ctx, risk);
            case DENY -> deny(user, ctx, risk);
        };
    }

    @PostMapping("/login/verify")
    public ResponseEntity<HttpResponse<?>> verifyLogin(
            @Valid @RequestBody StepUpRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        ClientContext ctx = clientContextResolver.resolve(httpRequest);
        UUID userId = stepUpChallenges.verify(request.getChallengeId(), request.getCode())
                .orElseThrow(() -> new InvalidStepUpCodeException(SystemMessages.INVALID_LOGIN_CODE.getMessage()));

        User user = userService.findUserById(userId);
        return completeLogin(user, ctx, null, LoginAttempt.Outcome.CHALLENGE_PASSED, response);
    }

    private ResponseEntity<HttpResponse<?>> completeLogin(
            User user,
            ClientContext ctx,
            RiskEngine.Assessment risk,
            LoginAttempt.Outcome outcome,
            HttpServletResponse response
    ) {
        String deviceHash = ctx.deviceHash();
        if (deviceHash == null || !riskEngine.isKnownDevice(user, ctx)) {
            byte[] token = new byte[32];
            SECURE_RANDOM.nextBytes(token);
            String deviceToken = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
            cookieService.addDeviceCookie(response, deviceToken);
            deviceHash = ClientContext.sha256(deviceToken);
        }
        riskEngine.record(user, ctx, outcome, risk, deviceHash);

        return startSession(user, SystemMessages.USER_LOGIN_SUCCESS, response);
    }

    private ResponseEntity<HttpResponse<?>> startSession(User user, SystemMessages message, HttpServletResponse response) {
        cookieService.addAuthCookie(response, jwtService.generateToken(user));
        cookieService.addRefreshCookie(response, tokenStore.issueRefreshToken(user));

        HttpResponse<AuthResponse> authResponseHttpResponse = HttpResponse
                .<AuthResponse>builder()
                    .data(AuthResponse
                            .builder()
                                .user(UserResponse.fromEntity(user))
                                .expiresIn(jwtService.getExpiration() / 1000)
                            .build())
                    .message(message.getMessage())
                    .status(HttpStatus.OK.value())
                .build();

        return ResponseEntity.ok(authResponseHttpResponse);
    }

    private ResponseEntity<HttpResponse<?>> challenge(User user, ClientContext ctx, RiskEngine.Assessment risk) {
        StepUpChallenges.Issued issued = stepUpChallenges.issue(user)
                .orElseThrow(() -> new TooManyLoginAttemptsException(SystemMessages.TOO_MANY_LOGIN_ATTEMPTS.getMessage()));

        riskEngine.record(user, ctx, LoginAttempt.Outcome.CHALLENGED, risk, ctx.deviceHash());
        mailService.sendLoginCode(user, issued.code());

        HttpResponse<StepUpResponse> httpResponse = HttpResponse
                .<StepUpResponse>builder()
                    .data(new StepUpResponse(issued.challengeId()))
                    .message(SystemMessages.LOGIN_CHALLENGE_SENT.getMessage())
                    .status(HttpStatus.ACCEPTED.value())
                .build();

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(httpResponse);
    }

    private ResponseEntity<HttpResponse<?>> deny(User user, ClientContext ctx, RiskEngine.Assessment risk) {
        riskEngine.record(user, ctx, LoginAttempt.Outcome.DENIED, risk, ctx.deviceHash());
        mailService.sendBlockedLoginAlert(user, ctx);
        throw new BadCredentialsException(SystemMessages.INVALID_CREDENTIALS.getMessage());
    }

    @GetMapping("/confirm")
    public ResponseEntity<HttpResponse<?>> confirmAccount(
             @RequestParam(name = "token", required = false) String tokenString
    ) {
        userConfirmationService.confirmAccount(tokenString);

        HttpResponse<?> httpResponse = HttpResponse.
                builder()
                    .status(HttpStatus.OK.value())
                    .message(SystemMessages.ACCOUNT_ACTIVATED_SUCCESS.getMessage())
                .build();

        return ResponseEntity.ok(httpResponse);
    }


    @PostMapping("/confirm/resend")
    public ResponseEntity<HttpResponse<?>> resendConfirmation(
            @Valid @RequestBody ResendConfirmationRequest request
    ) {
        userConfirmationService.resendConfirmation(request.getEmail());

        HttpResponse<?> httpResponse = HttpResponse.
                builder()
                    .status(HttpStatus.ACCEPTED.value())
                    .message(SystemMessages.CONFIRMATION_RESENT.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(httpResponse);
    }

    @PostMapping("/refresh")
    public ResponseEntity<HttpResponse<?>> refresh(
            @CookieValue(name = "${app.security.cookie.refresh-name:refresh_token}", required = false) String refreshToken,
            HttpServletResponse response
    ) {
        User user = tokenStore.consumeRefreshToken(refreshToken)
                .map(userService::findUserById)
                .filter(User::isEnabled)
                .orElseThrow(() -> new InvalidSessionException(SystemMessages.SESSION_EXPIRED.getMessage()));

        return startSession(user, SystemMessages.SESSION_REFRESHED, response);
    }

    @PostMapping("/logout")
    public ResponseEntity<HttpResponse<?>> logout(
            @CookieValue(name = "${app.security.cookie.name:access_token}", required = false) String accessToken,
            @CookieValue(name = "${app.security.cookie.refresh-name:refresh_token}", required = false) String refreshToken,
            HttpServletResponse response
    ) {
        if (accessToken != null) {
            jwtService.verify(accessToken).ifPresent(tokenStore::revokeAccessToken);
        }
        tokenStore.revokeRefreshToken(refreshToken);
        cookieService.removeAuthCookie(response);
        cookieService.removeRefreshCookie(response);

        HttpResponse<?> httpResponse = HttpResponse.
                builder()
                    .status(HttpStatus.OK.value())
                    .message(SystemMessages.USER_LOGOUT_SUCCESS.getMessage())
                .build();

        return ResponseEntity.ok(httpResponse);
    }

}
