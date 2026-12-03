package com.duoc.syncpass.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Matriz de roles: recorre TODAS las rutas protegidas con la cadena de filtros completa y comprueba que
 * sin token responden 401 y que cada rol que NO corresponde recibe 403. Solo comprueba el rechazo (la seguridad se evalúa
 * antes de parsear el cuerpo y de llamar a un servicio), así que no toca la base ni Cognito.
 *
 * Si se agrega una ruta o se cambia una regla de SecurityConfig, esta tabla debe actualizarse: es la lista de quién puede qué.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoleMatrixTest {

    private static final String C = "COORDINADOR";
    private static final String M = "MONITOR";
    private static final String A = "ASISTENTE";
    private static final List<String> ROLES = List.of(C, M, A);

    /** método, ruta, roles que SÍ pueden entrar. */
    private record Route(HttpMethod metodo, String ruta, List<String> permitidos) {
        @Override
        public String toString() {
            return metodo + " " + ruta + " (solo " + permitidos + ")";
        }
    }

    static Stream<Route> rutas() {
        return Stream.of(
                // Solo coordinador
                new Route(HttpMethod.GET, "/api/asistentes", List.of(C)),
                new Route(HttpMethod.POST, "/api/asistentes", List.of(C)),
                new Route(HttpMethod.PUT, "/api/asistentes/1", List.of(C)),
                new Route(HttpMethod.DELETE, "/api/asistentes/1", List.of(C)),
                new Route(HttpMethod.GET, "/api/informes", List.of(C)),
                new Route(HttpMethod.GET, "/api/eventos/1/resumen", List.of(C)),
                new Route(HttpMethod.GET, "/api/eventos/1/asistencias", List.of(C)),
                new Route(HttpMethod.GET, "/api/eventos/1/comentarios", List.of(C)),
                new Route(HttpMethod.POST, "/api/eventos", List.of(C)),
                new Route(HttpMethod.PUT, "/api/eventos/1", List.of(C)),
                new Route(HttpMethod.DELETE, "/api/eventos/1", List.of(C)),
                new Route(HttpMethod.POST, "/api/proyectos", List.of(C)),
                new Route(HttpMethod.PUT, "/api/proyectos/1", List.of(C)),
                new Route(HttpMethod.DELETE, "/api/proyectos/1", List.of(C)),
                new Route(HttpMethod.POST, "/api/auth/registro", List.of(C)),
                // Equipo en terreno: monitor y coordinador
                new Route(HttpMethod.GET, "/api/sync/catalogo", List.of(M, C)),
                new Route(HttpMethod.POST, "/api/sync/asistentes", List.of(M, C)),
                new Route(HttpMethod.POST, "/api/sync/asistencias", List.of(M, C)),
                new Route(HttpMethod.POST, "/api/sync/encuestas", List.of(M, C)),
                new Route(HttpMethod.POST, "/api/notificar", List.of(M, C)),
                // Cuenta del asistente
                new Route(HttpMethod.GET, "/api/mi/perfil", List.of(A)),
                new Route(HttpMethod.GET, "/api/mi/talleres", List.of(A)),
                new Route(HttpMethod.POST, "/api/mi/talleres/1/inscripcion", List.of(A)),
                new Route(HttpMethod.DELETE, "/api/mi/talleres/1/inscripcion", List.of(A)));
    }

    @Autowired private MockMvc mvc;
    @MockitoBean private JwtDecoder jwtDecoder;

    private static Jwt accessToken(String grupo) {
        return Jwt.withTokenValue("t").header("alg", "RS256").subject("sub-" + grupo)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .claim("token_use", "access").claim("client_id", "client-de-prueba")
                .claim("cognito:groups", List.of(grupo)).build();
    }

    @BeforeEach
    void tokens() {
        for (String rol : ROLES) {
            when(jwtDecoder.decode("tok-" + rol)).thenReturn(accessToken(rol));
        }
    }

    private int llamar(Route r, String token) throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(r.metodo(), r.ruta()).contentType(MediaType.APPLICATION_JSON).content("{}");
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req).andReturn().getResponse().getStatus();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rutas")
    @DisplayName("Sin token -> 401")
    void sinTokenEs401(Route r) throws Exception {
        assertEquals(401, llamar(r, null), r.toString());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rutas")
    @DisplayName("Cada rol que no corresponde -> 403")
    void rolIncorrectoEs403(Route r) throws Exception {
        for (String rol : ROLES) {
            if (!r.permitidos().contains(rol)) {
                assertEquals(403, llamar(r, "tok-" + rol), r + " con el rol " + rol);
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rutas")
    @DisplayName("Los roles permitidos pasan la seguridad (no son 401 ni 403)")
    void rolPermitidoPasaLaSeguridad(Route r) throws Exception {
        for (String rol : r.permitidos()) {
            int estado = llamar(r, "tok-" + rol);
            org.junit.jupiter.api.Assertions.assertTrue(estado != 401 && estado != 403,
                    r + " con el rol " + rol + " respondió " + estado);
        }
    }
}
