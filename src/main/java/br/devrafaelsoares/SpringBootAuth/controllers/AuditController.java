package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.dtos.HttpResponse;
import br.devrafaelsoares.SpringBootAuth.dtos.LoginAttemptResponse;
import br.devrafaelsoares.SpringBootAuth.repositories.LoginAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

    private static final int MAX_PAGE_SIZE = 100;

    private final LoginAttemptRepository loginAttemptRepository;

    @GetMapping("/login-attempts")
    @PreAuthorize("hasAuthority('AUDIT:LOG:READ')")
    @Transactional(readOnly = true)
    public ResponseEntity<HttpResponse<List<LoginAttemptResponse>>> loginAttempts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
        List<LoginAttemptResponse> attempts = loginAttemptRepository.findAllByOrderByCreatedAtDesc(pageRequest)
                .map(LoginAttemptResponse::fromEntity)
                .getContent();

        HttpResponse<List<LoginAttemptResponse>> httpResponse = HttpResponse
                .<List<LoginAttemptResponse>>builder()
                    .data(attempts)
                    .status(HttpStatus.OK.value())
                .build();

        return ResponseEntity.ok(httpResponse);
    }

}
