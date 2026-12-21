package com.example.interview_backend.security.jwt;

import com.example.interview_backend.domain.member.entity.MemberRole;
import com.example.interview_backend.security.AuthMember;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private static final String ROLE_CLAIM = "role";
    private static final String SESSION_ID_CLAIM = "sid";

    private final SecretKey key;

    @Getter
    private final long accessTokenValiditySeconds;

    public JwtTokenProvider(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        this.accessTokenValiditySeconds = properties.accessTokenValiditySeconds();
    }

    public String createAccessToken(Long memberId, MemberRole role, String sessionId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim(ROLE_CLAIM, role.name())
                .claim(SESSION_ID_CLAIM, sessionId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTokenValiditySeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public AuthMember parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        try {
            Long memberId = Long.valueOf(claims.getSubject());
            MemberRole role = MemberRole.valueOf(claims.get(ROLE_CLAIM, String.class));
            String sessionId = claims.get(SESSION_ID_CLAIM, String.class);
            if (sessionId == null || sessionId.isBlank()) {
                throw new JwtException("Missing sid claim");
            }
            return new AuthMember(memberId, role, sessionId);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new JwtException("Invalid token claims", e);
        }
    }

}
