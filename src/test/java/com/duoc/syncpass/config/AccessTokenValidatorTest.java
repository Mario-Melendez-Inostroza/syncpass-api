package com.duoc.syncpass.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Un access token de Cognito se acepta; un id token o un token de otra aplicación, no.
 * (El emisor, la firma y la caducidad los comprueba JwtValidators, no esta clase.)
 */
class AccessTokenValidatorTest {

    private static final String CLIENT = "client-de-esta-api";

    private static Jwt token(String tokenUse, String clientId) {
        Jwt.Builder b = Jwt.withTokenValue("t")
                .header("alg", "RS256")
                .subject("sub-ficticio")
                .issuedAt(Instant.parse("2026-12-01T10:00:00Z"))
                .expiresAt(Instant.parse("2026-12-01T11:00:00Z"));
        if (tokenUse != null) b.claim("token_use", tokenUse);
        if (clientId != null) b.claim("client_id", clientId);
        return b.build();
    }

    @Test
    @DisplayName("Un access token emitido para este App Client se acepta")
    void accessTokenValido() {
        OAuth2TokenValidatorResult r = new AccessTokenValidator(CLIENT).validate(token("access", CLIENT));
        assertFalse(r.hasErrors());
    }

    @Test
    @DisplayName("Un id token (token_use=id) se rechaza: solo sirve para identificar al usuario, no como credencial")
    void idTokenSeRechaza() {
        OAuth2TokenValidatorResult r = new AccessTokenValidator(CLIENT).validate(token("id", null));
        assertTrue(r.hasErrors());
        assertTrue(r.getErrors().iterator().next().getDescription().contains("token_use"));
    }

    @Test
    @DisplayName("Un token sin token_use se rechaza")
    void sinTokenUse() {
        assertTrue(new AccessTokenValidator(CLIENT).validate(token(null, CLIENT)).hasErrors());
    }

    @Test
    @DisplayName("Un access token de OTRA aplicación (client_id distinto) se rechaza")
    void clientDistinto() {
        OAuth2TokenValidatorResult r = new AccessTokenValidator(CLIENT).validate(token("access", "client-ajeno"));
        assertTrue(r.hasErrors());
        assertTrue(r.getErrors().iterator().next().getDescription().contains("client_id"));
    }

    @Test
    @DisplayName("Un access token sin client_id se rechaza cuando hay un client configurado")
    void sinClientId() {
        assertTrue(new AccessTokenValidator(CLIENT).validate(token("access", null)).hasErrors());
    }

    @Test
    @DisplayName("Sin client configurado solo se exige token_use=access (no se compara client_id)")
    void sinClientConfigurado() {
        assertFalse(new AccessTokenValidator("").validate(token("access", "cualquiera")).hasErrors());
        assertFalse(new AccessTokenValidator(null).validate(token("access", null)).hasErrors());
        assertTrue(new AccessTokenValidator("").validate(token("id", null)).hasErrors());
    }
}
