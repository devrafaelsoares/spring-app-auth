package br.devrafaelsoares.SpringBootAuth.dtos;

import br.devrafaelsoares.SpringBootAuth.domain.user.LoginAttempt;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record LoginAttemptResponse(
        String username,
        String ip,
        String browser,
        String os,
        int score,
        String reasons,
        LoginAttempt.Outcome outcome,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
) {

    public static LoginAttemptResponse fromEntity(LoginAttempt attempt) {
        return new LoginAttemptResponse(
                attempt.getUser().getUsername(),
                attempt.getIp(),
                attempt.getBrowser(),
                attempt.getOs(),
                attempt.getScore(),
                attempt.getReasons(),
                attempt.getOutcome(),
                attempt.getCreatedAt()
        );
    }

}
