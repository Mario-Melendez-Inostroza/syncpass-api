package com.duoc.syncpass.config;

import com.duoc.syncpass.model.UserAccount;
import com.duoc.syncpass.service.AuthService;
import com.duoc.syncpass.enrollment.service.MyAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Quién puede crear cuentas del equipo (rol MONITOR) con POST /api/auth/registro.
 *
 * Antes era una ruta pública: quien llegara a la EC2 sin pasar por API Gateway podía crear cuentas MONITOR sin control.
 * Ahora exige un COORDINADOR autenticado. El JwtDecoder y los servicios están sustituidos por dobles: aquí solo importa
 * quién llega al servicio (cadena de filtros completa, sin Cognito ni red).
 */
@SpringBootTest
@AutoConfigureMockMvc
class TeamSignUpSecurityTest {

    private static final String CUERPO =
            "{\"email\":\"monitor.nuevo@example.com\",\"password\":\"Password-de-prueba-1!\",\"nombre\":\"Monitor Nuevo\"}";

    @Autowired private MockMvc mvc;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private AuthService authService;
    @MockitoBean private MyAccountService miCuentaService;

    private static Jwt access(String sub, String grupo) {
        return Jwt.withTokenValue("t").header("alg", "RS256").subject(sub)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .claim("token_use", "access").claim("client_id", "client-de-prueba")
                .claim("cognito:groups", List.of(grupo)).build();
    }

    @BeforeEach
    void preparar() {
        when(jwtDecoder.decode("tok-coordinador")).thenReturn(access("sub-coord", "COORDINADOR"));
        when(jwtDecoder.decode("tok-monitor")).thenReturn(access("sub-monitor", "MONITOR"));
        when(jwtDecoder.decode("tok-asistente")).thenReturn(access("sub-asistente", "ASISTENTE"));
        UserAccount creado = new UserAccount();
        creado.setId("sub-nuevo");
        creado.setEmail("monitor.nuevo@example.com");
        creado.setRoles(Set.of("MONITOR"));
        when(authService.registrar(anyString(), anyString(), anyString())).thenReturn(creado);
    }

    private org.springframework.test.web.servlet.ResultActions registrar(String token) throws Exception {
        var req = post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(CUERPO);
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    @Test
    @DisplayName("Sin token -> 401 y no se crea ninguna cuenta")
    void sinToken() throws Exception {
        registrar(null).andExpect(status().isUnauthorized());
        verify(authService, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Un MONITOR no puede crear cuentas -> 403")
    void monitorNo() throws Exception {
        registrar("tok-monitor").andExpect(status().isForbidden());
        verify(authService, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Un ASISTENTE no puede crear cuentas del equipo -> 403")
    void asistenteNo() throws Exception {
        registrar("tok-asistente").andExpect(status().isForbidden());
        verify(authService, never()).registrar(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Un COORDINADOR sí puede crear la cuenta -> 200 y el servicio se invoca")
    void coordinadorSi() throws Exception {
        registrar("tok-coordinador").andExpect(status().isOk());
        verify(authService).registrar("monitor.nuevo@example.com", "Password-de-prueba-1!", "Monitor Nuevo");
    }

    @Test
    @DisplayName("El registro de asistentes sigue siendo público (no pide token)")
    void registroAsistenteSigueAbierto() throws Exception {
        mvc.perform(post("/api/auth/registro-asistente").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"Password-de-prueba-1!\",\"tipo\":\"VECINO\"}"))
                .andExpect(status().isOk());
    }
}
