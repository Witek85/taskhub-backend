package pl.witold.taskhub.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.ZoneOffset;

@Repository
@RequiredArgsConstructor
public class RevokedTokenRepository {

    private final JdbcTemplate jdbcTemplate;

    public void revoke(String jti, Instant expiresAt) {
        jdbcTemplate.update("""
                INSERT INTO revoked_tokens (jti, expires_at)
                VALUES (?, ?)
                ON CONFLICT (jti) DO NOTHING
                """,
                jti,
                expiresAt.atOffset(ZoneOffset.UTC)
        );
    }

    public boolean existsById(String jti) {
        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM revoked_tokens
                            WHERE jti = ?
                        )
                        """, Boolean.class, jti)
        );
    }

    @Scheduled(fixedDelay = 3600000)
    public void deleteExpiredTokens() {
        jdbcTemplate.update("""
                DELETE FROM revoked_tokens
                WHERE expires_at < ?
                """,
                Instant.now()
                        .minusSeconds(60)
                        .atOffset(ZoneOffset.UTC)
        );
    }
}