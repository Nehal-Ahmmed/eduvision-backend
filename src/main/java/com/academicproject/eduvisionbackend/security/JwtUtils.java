package com.academicproject.eduvisionbackend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Collections;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private int jwtExpirationMs;

    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private Map<String, Object> getPayloadClaims(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length >= 2) {
                String payload = parts[1];
                byte[] decodedBytes = Base64.getUrlDecoder().decode(payload);
                String decodedJson = new String(decodedBytes, java.nio.charset.StandardCharsets.UTF_8);
                ObjectMapper mapper = new ObjectMapper();
                return mapper.readValue(decodedJson, Map.class);
            }
        } catch (Exception e) {
            logger.error("Error parsing JWT payload manually: {}", e.getMessage());
        }
        return Collections.emptyMap();
    }

    public String getUsernameFromToken(String token) {
        Map<String, Object> claims = getPayloadClaims(token);
        if (claims.containsKey("email")) {
            Object email = claims.get("email");
            if (email instanceof String) {
                return (String) email;
            }
        }
        if (claims.containsKey("sub")) {
            Object sub = claims.get("sub");
            if (sub instanceof String) {
                return (String) sub;
            }
        }
        return null;
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username != null && username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    private boolean isTokenExpired(String token) {
        Map<String, Object> claims = getPayloadClaims(token);
        if (claims.containsKey("exp")) {
            Object expVal = claims.get("exp");
            long expTimeSec;
            if (expVal instanceof Number) {
                expTimeSec = ((Number) expVal).longValue();
            } else if (expVal instanceof String) {
                expTimeSec = Long.parseLong((String) expVal);
            } else {
                return false;
            }
            Date expiration = new Date(expTimeSec * 1000);
            return expiration.before(new Date());
        }
        return false;
    }
}
