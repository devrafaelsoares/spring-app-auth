package br.devrafaelsoares.SpringBootAuth.domain.user;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "login_attempts", indexes = {
        @Index(columnList = "user_id"),
        @Index(columnList = "deviceHash"),
        @Index(columnList = "createdAt")
})
@EntityListeners(AuditingEntityListener.class)
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class LoginAttempt {

    public enum Outcome { REGISTERED, ALLOWED, NOTIFIED, CHALLENGED, CHALLENGE_PASSED, DENIED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String ip;
    private String network;
    private String browser;
    private String os;
    private String headerHash;
    private String deviceHash;

    private int score;

    @Column(length = 1000)
    private String reasons;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    private boolean trusted;

    @CreatedDate
    private LocalDateTime createdAt;

}
