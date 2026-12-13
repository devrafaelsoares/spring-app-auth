package br.devrafaelsoares.SpringBootAuth.controllers;

import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import br.devrafaelsoares.SpringBootAuth.dtos.HttpResponse;
import br.devrafaelsoares.SpringBootAuth.dtos.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @GetMapping("/me")
    public ResponseEntity<HttpResponse<UserResponse>> me(@AuthenticationPrincipal User user) {
        HttpResponse<UserResponse> httpResponse = HttpResponse
                .<UserResponse>builder()
                    .data(UserResponse.fromEntity(user))
                    .status(HttpStatus.OK.value())
                .build();

        return ResponseEntity.ok(httpResponse);
    }

}
