package br.devrafaelsoares.SpringBootAuth.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record AuthResponse(UserResponse user, @JsonProperty("expires_in") long expiresIn) {}
