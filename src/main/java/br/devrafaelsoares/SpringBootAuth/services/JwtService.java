package br.devrafaelsoares.SpringBootAuth.services;

import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.util.Optional;

public interface JwtService {

    String generateToken(User user);

    Optional<DecodedJWT> verify(String token);

    long getExpiration();

}
