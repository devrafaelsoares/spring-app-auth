package br.devrafaelsoares.SpringBootAuth.repositories;

import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt;
import br.devrafaelsoares.SpringBootAuth.domain.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, UUID> {

    boolean existsByUserAndDeviceHashAndTrustedTrue(User user, String deviceHash);

    boolean existsByDeviceHashAndTrustedTrue(String deviceHash);

    boolean existsByUserAndBrowserAndTrustedTrue(User user, String browser);

    boolean existsByUserAndOsAndTrustedTrue(User user, String os);

    boolean existsByUserAndNetworkAndTrustedTrue(User user, String network);

    boolean existsByUserAndOutcomeNotAndTrustedTrue(User user, LoginAttempt.Outcome outcome);

    boolean existsByUserAndOutcomeAndBrowserAndOsAndNetwork(
            User user, LoginAttempt.Outcome outcome, String browser, String os, String network);

    @EntityGraph(attributePaths = "user")
    Page<LoginAttempt> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Transactional
    long deleteByCreatedAtBefore(LocalDateTime limit);

}
