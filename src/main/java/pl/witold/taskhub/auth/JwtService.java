package pl.witold.taskhub.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pl.witold.taskhub.user.User;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final RevokedTokenRepository revokedTokenRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-ms}")
    private long jwtExpirationMs;

    public String generateToken(User user) {
        Date now = new Date();
        Date expiration = new Date(
                now.getTime() + jwtExpirationMs
        );

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer("taskhub")
                .subject(user.getUsername())
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseValidToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .requireIssuer("taskhub")
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String jti = claims.getId();

        if (jti == null || jti.isBlank()) {
            throw new JwtException("Missing token ID");
        }

        if (claims.getSubject() == null
                || claims.getSubject().isBlank()) {
            throw new JwtException("Missing subject");
        }

        if (claims.getExpiration() == null
                || !claims.getExpiration().after(new Date())) {
            throw new JwtException("Invalid token expiration");
        }

        if (revokedTokenRepository.existsById(jti)) {
            throw new JwtException("Token has been revoked");
        }

        return claims;
    }

    public void revokeToken(Claims claims) {
        revokedTokenRepository.revoke(
                claims.getId(),
                claims.getExpiration().toInstant()
        );
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(
                jwtSecret.getBytes(StandardCharsets.UTF_8)
        );
    }
}