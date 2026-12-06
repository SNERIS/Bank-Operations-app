package com.my1project.my1projecg.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
    }

    @Test
    void generatedToken_extractsCorrectUsername() {
        String token = jwtService.generateToken("filan");

        assertEquals("filan", jwtService.extractUsername(token));
    }

    @Test
    void isTokenValid_returnsTrueForMatchingUsername() {
        String token = jwtService.generateToken("filan");

        assertTrue(jwtService.isTokenValid(token, "filan"));
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUsername() {
        String token = jwtService.generateToken("filan");

        assertFalse(jwtService.isTokenValid(token, "tjetri"));
    }

    @Test
    void extractUsername_throwsForGarbageToken() {
        assertThrows(JwtException.class,
                () -> jwtService.extractUsername("jo-nje-token-valid"));
    }

    @Test
    void extractUsername_throwsForTamperedToken() {
        String token = jwtService.generateToken("filan");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThrows(JwtException.class,
                () -> jwtService.extractUsername(tampered));
    }

    @Test
    void token_expiresInAbout24Hours() {
        String token = jwtService.generateToken("filan");

        Date expiration = jwtService.extractClaim(token, Claims::getExpiration);
        long millisUntilExpiry = expiration.getTime() - System.currentTimeMillis();

        long twentyFourHours = 24L * 60 * 60 * 1000;
        assertTrue(millisUntilExpiry > twentyFourHours - 60_000,
                "Token-i duhet të skadojë pas afërsisht 24 orësh");
        assertTrue(millisUntilExpiry <= twentyFourHours,
                "Token-i nuk duhet të jetë valid më gjatë se 24 orë");
    }

    @Test
    void extractClaim_returnsIssuedAtInThePast() {
        String token = jwtService.generateToken("filan");

        Date issuedAt = jwtService.extractClaim(token, Claims::getIssuedAt);

        assertNotNull(issuedAt);
        assertFalse(issuedAt.after(new Date()));
    }
}
