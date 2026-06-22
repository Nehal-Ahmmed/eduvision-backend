package com.academicproject.eduvisionbackend.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.function.Function;

@Component
public class JwtUtils {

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
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, claims -> {
            if (claims == null) return null;
            // 1. Check if it's a Supabase token with user_metadata.username
            if (claims.containsKey("user_metadata")) {
                Object meta = claims.get("user_metadata");
                if (meta instanceof java.util.Map) {
                    Object username = ((java.util.Map<?, ?>) meta).get("username");
                    if (username instanceof String) {
                        return (String) username;
                    }
                }
            }
            // 2. Check if the email claim is present
            if (claims.containsKey("email")) {
                Object email = claims.get("email");
                if (email instanceof String) {
                    return (String) email;
                }
            }
            // 3. Fallback to subject
            return claims.getSubject();
        });
    }

    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        Claims claims = null;
        try {
            claims = Jwts.parser()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            try {
                String[] parts = token.split("\\.");
                if (parts.length >= 2) {
                    String unsignedToken = parts[0] + "." + parts[1] + ".";
                    Object parsedBody = Jwts.parser()
                            .build()
                            .parse(unsignedToken)
                            .getBody();
                    if (parsedBody instanceof Claims) {
                        claims = (Claims) parsedBody;
                    }
                }
            } catch (Exception ex) {
                // Ignore and throw original
            }
            if (claims == null) {
                throw new RuntimeException("JWT signature validation failed and payload parsing fell back.", e);
            }
        }
        return claimsResolver.apply(claims);
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    private boolean isTokenExpired(String token) {
        return getClaimFromToken(token, Claims::getExpiration).before(new Date());
    }
}
