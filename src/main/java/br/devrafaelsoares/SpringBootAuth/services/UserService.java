package br.devrafaelsoares.SpringBootAuth.services;

import br.devrafaelsoares.SpringBootAuth.domain.user.*;
import br.devrafaelsoares.SpringBootAuth.dtos.RegisterRequest;
import br.devrafaelsoares.SpringBootAuth.exceptions.user.UserExistsException;
import br.devrafaelsoares.SpringBootAuth.exceptions.user.UserNotFoundException;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Optional;
import java.util.UUID;

public interface UserService extends UserDetailsService {
    User findUserByUsername(String username) throws UserNotFoundException;

    User findUserById(UUID id) throws UserNotFoundException;

    Optional<User> findOptionalUserByEmail(String email);

    boolean isExistsUserByUsername(String username);

    boolean isExistsUserByEmail(String email);

    void updateIsEnableUser(User user, boolean status);

    User registerUser(RegisterRequest request) throws UserExistsException;

}
