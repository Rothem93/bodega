package com.molinero.bodega.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    static final String EMITIDO_MS = "emitidoMs";

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMs = properties.expirationMs();
    }

    public String generateToken(UserDetails userDetails) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(Date.from(now))
                // iat va en segundos; esto permite invalidar los tokens anteriores a un cambio de contraseña al milisegundo.
                .claim(EMITIDO_MS, now.toEpochMilli())
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    /**
     * Válido si es de ese usuario, no ha caducado y se emitió después del último cambio de contraseña
     * ({@code credencialesDesde}).
     */
    public boolean isTokenValid(String token, UserDetails userDetails, java.time.LocalDateTime credencialesDesde) {
        var claims = extractClaims(token);
        if (!claims.getSubject().equalsIgnoreCase(userDetails.getUsername())) return false;
        if (claims.getExpiration().before(new Date())) return false;
        if (credencialesDesde == null) return true;
        var milis = claims.get(EMITIDO_MS, Long.class);
        var instante = milis != null ? Instant.ofEpochMilli(milis) : claims.getIssuedAt().toInstant();
        var emitido = java.time.LocalDateTime.ofInstant(instante, java.time.ZoneId.systemDefault());
        return !emitido.isBefore(credencialesDesde);
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
