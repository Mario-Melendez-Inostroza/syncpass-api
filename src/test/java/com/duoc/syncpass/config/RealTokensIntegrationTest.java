package com.duoc.syncpass.config;

import com.duoc.syncpass.sync.service.SyncService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de punta a punta del JwtDecoder REAL: se sirve un JWKS local, se firman tokens con RSA y se comprueba qué acepta la API.
 *
 * Es lo único que ejercita que AccessTokenValidator está de verdad conectado al decoder (SyncSecurityTest usa un doble de
 * JwtDecoder y AccessTokenValidatorTest prueba solo la regla). Sin red real: el JWKS lo sirve un servidor HTTP local.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RealTokensIntegrationTest {

    /** Debe coincidir con aws.cognito.client-id de src/test/resources/application.yml. */
    private static final String CLIENT_DE_ESTA_API = "test-client-id";

    private static final RSAKey CLAVE;
    private static final RSAKey OTRA_CLAVE;
    private static final HttpServer JWKS;

    static {
        try {
            CLAVE = new RSAKeyGenerator(2048).keyID("clave-de-prueba").generate();
            OTRA_CLAVE = new RSAKeyGenerator(2048).keyID("clave-de-prueba").generate(); // mismo kid, otra clave: firma inválida
            byte[] cuerpo = new JWKSet(CLAVE.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            JWKS = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            JWKS.createContext("/jwks", ex -> {
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(200, cuerpo.length);
                ex.getResponseBody().write(cuerpo);
                ex.close();
            });
            JWKS.start();
        } catch (JOSEException | IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void jwks(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> "http://localhost:" + JWKS.getAddress().getPort() + "/jwks");
    }

    @AfterAll
    static void cerrar() {
        JWKS.stop(0);
    }

    @Autowired private MockMvc mvc;
    @MockitoBean private SyncService syncService;

    private static String firmar(RSAKey clave, String tokenUse, String clientId, long venceEnSegundos) throws JOSEException {
        Instant ahora = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .subject("sub-ficticio")
                .issueTime(Date.from(ahora))
                .expirationTime(Date.from(ahora.plusSeconds(venceEnSegundos)))
                .claim("cognito:groups", List.of("MONITOR"));
        if (tokenUse != null) claims.claim("token_use", tokenUse);
        if (clientId != null) claims.claim("client_id", clientId);
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(clave.getKeyID()).build(), claims.build());
        jwt.sign(new RSASSASigner(clave));
        return jwt.serialize();
    }

    private int llamar(String token) throws Exception {
        return mvc.perform(get("/api/sync/catalogo").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("Un access token firmado, vigente y emitido para este App Client entra (no es 401 ni 403)")
    void accessTokenValido() throws Exception {
        int estado = llamar(firmar(CLAVE, "access", CLIENT_DE_ESTA_API, 600));
        org.junit.jupiter.api.Assertions.assertTrue(estado != 401 && estado != 403, "esperaba que pasara la seguridad y fue " + estado);
    }

    @Test
    @DisplayName("Un ID TOKEN válido y firmado ya NO se acepta como credencial -> 401")
    void idTokenSeRechaza() throws Exception {
        mvc.perform(get("/api/sync/catalogo").header("Authorization", "Bearer " + firmar(CLAVE, "id", null, 600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un access token de OTRA aplicación (client_id ajeno) -> 401")
    void clientAjeno() throws Exception {
        mvc.perform(get("/api/sync/catalogo").header("Authorization", "Bearer " + firmar(CLAVE, "access", "client-ajeno", 600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un access token caducado -> 401")
    void caducado() throws Exception {
        mvc.perform(get("/api/sync/catalogo").header("Authorization", "Bearer " + firmar(CLAVE, "access", CLIENT_DE_ESTA_API, -3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token firmado con otra clave (firma inválida) -> 401")
    void firmaInvalida() throws Exception {
        mvc.perform(get("/api/sync/catalogo").header("Authorization", "Bearer " + firmar(OTRA_CLAVE, "access", CLIENT_DE_ESTA_API, 600)))
                .andExpect(status().isUnauthorized());
    }
}
