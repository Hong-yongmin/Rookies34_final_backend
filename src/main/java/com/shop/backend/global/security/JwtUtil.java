package com.shop.backend.global.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtUtil {

    // 서명·검증에 사용할 시크릿 키 (application.properties의 jwt.secret ← 환경변수 JWT_SECRET)
    private final SecretKey key;

    public JwtUtil(@Value("${jwt.secret}") String secret){
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String id){
        return Jwts.builder()
                .subject(id)
                .signWith(key, Jwts.SIG.HS256) // 시크릿 키로 HS256 서명 고정 (발급시간·만료는 아직 미포함)
                .compact(); // id를 이용하여 서명된 JWT 토큰 생성
    }

    public String extractClaims(String token){
        Claims claims = Jwts.parser()
                .verifyWith(key) // 요청에 포함된 JWT 토큰의 서명을 시크릿 키로 검증
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return claims.getSubject(); // JWT 토큰에서 id를 추출하여 반환
    }
}
