package br.devrafaelsoares.SpringBootAuth.dtos;

import br.devrafaelsoares.SpringBootAuth.domain.user.Privilege;
import br.devrafaelsoares.SpringBootAuth.domain.user.Role;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder
public record UserResponse(String name, String username, String email, boolean enabled, List<String> roles, List<String> privileges) {

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .name(user.getName())
                .username(user.getUsername())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .roles(user.getRoles().stream()
                        .map(Role::getName)
                        .toList())
                .privileges(user.getPrivileges().stream()
                        .map(Privilege::getName)
                        .toList())
                .build();
    }

}
