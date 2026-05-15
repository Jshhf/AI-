package com.qiuzhi.agent.security;

import com.qiuzhi.agent.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey secretKey;
    private final AppProperties appProperties;

    public JwtTokenService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.secretKey = Keys.hmacShaKeyFor(normalizeSecret(appProperties.getJwtSecret()));
    }

    public String createToken(CurrentUser currentUser) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(currentUser.getUserId()))
                .claim("username", currentUser.getUsername())
                .claim("displayName", currentUser.getDisplayName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(appProperties.getJwtExpireHours(), ChronoUnit.HOURS)))
                .signWith(secretKey)
                .compact();
    }

    public CurrentUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return CurrentUser.builder()
                .userId(Long.parseLong(claims.getSubject()))
                .username(claims.get("username", String.class))
                .displayName(claims.get("displayName", String.class))
                .build();
    }

    private byte[] normalizeSecret(String secret) {
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        if (raw.length >= 32) {
            return raw;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(raw);
        } catch (Exception exception) {
            return Decoders.BASE64.decode(Encoders.BASE64.encode(raw));
        }
    }
}
