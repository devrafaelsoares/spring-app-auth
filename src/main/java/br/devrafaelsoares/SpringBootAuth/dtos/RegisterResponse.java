package br.devrafaelsoares.SpringBootAuth.dtos;

import br.devrafaelsoares.SpringBootAuth.domain.user.UserStatus;
import lombok.Builder;

@Builder
public record RegisterResponse(String id, String email, String status) {}
