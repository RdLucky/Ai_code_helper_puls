package com.yupi.aicodehelper.security;

import com.yupi.aicodehelper.config.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final SecurityProperties props;

    public JwtService(SecurityProperties props) {
        this.props = props;
    }

    public String generateToken(String userId, Map<String, Object> additionalClaims) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(props.getExpirationSeconds());
        return Jwts.builder()
                .subject(userId)
                .claims(additionalClaims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(getKey(), Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getKey() {
        String secret = props.getSecret();
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}


