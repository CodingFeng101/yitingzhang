package com.club.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokens {
    private final SecretKey key;

    public JwtTokens(@Value("${auth.jwt-secret}") String secret) {
        key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
                : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issue(long userId) {
        Instant now = Instant.now();
        return Jwts.builder().subject(Long.toString(userId)).issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofDays(7)))).signWith(key).compact();
    }

    public long userId(String token) {
        return Long.parseLong(Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload().getSubject());
    }
}
