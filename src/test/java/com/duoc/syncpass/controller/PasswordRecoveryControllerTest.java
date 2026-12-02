package com.duoc.syncpass.controller;

import com.duoc.syncpass.exception.GlobalExceptionHandler;
import com.duoc.syncpass.enrollment.service.MyAccountService;
import com.duoc.syncpass.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CodeMismatchException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExpiredCodeException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidPasswordException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TooManyRequestsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de la recuperación de contraseña (RF-23): validación de la entrada y traducción de los errores de Cognito.
 * AuthService está sustituido: no hay Cognito ni correo. (MockMvc standalone: no prueba SecurityConfig.)
 */
class PasswordRecoveryControllerTest {

    private AuthService authService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        authService = mock(AuthService.class);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(authService, mock(MyAccountService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions solicitar(String json) throws Exception {
        return mvc.perform(post("/api/auth/olvide-contrasena/solicitar").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions confirmar(String json) throws Exception {
        return mvc.perform(post("/api/auth/olvide-contrasena/confirmar").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String confirmacion(String codigo, String nueva) {
        return "{\"email\":\"vecina@example.com\",\"codigo\":\"" + codigo + "\",\"nuevaContrasena\":\"" + nueva + "\"}";
    }

    // ------------------------------------------------------------------ paso 1: pedir el código

    @Test
    @DisplayName("Solicitar: un correo válido pide el código y responde 200")
    void solicitarOk() throws Exception {
        solicitar("{\"email\":\"vecina@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(authService).solicitarRecuperacionContrasena("vecina@example.com");
    }

    @Test
    @DisplayName("Solicitar: un correo mal formado o vacío -> 400 y no se llama a Cognito")
    void solicitarInvalido() throws Exception {
        solicitar("{\"email\":\"sin-arroba\"}").andExpect(status().isBadRequest());
        solicitar("{\"email\":\"\"}").andExpect(status().isBadRequest());
        solicitar("{}").andExpect(status().isBadRequest());
        verify(authService, never()).solicitarRecuperacionContrasena(anyString());
    }

    @Test
    @DisplayName("Solicitar: un correo sin cuenta responde 404 (permite saber qué correos existen: riesgo bajo documentado)")
    void solicitarUsuarioInexistente() throws Exception {
        doThrow(UserNotFoundException.builder().message("detalle interno de AWS").build())
                .when(authService).solicitarRecuperacionContrasena(anyString());

        solicitar("{\"email\":\"nadie@example.com\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Usuario no encontrado"));
    }

    @Test
    @DisplayName("Solicitar: demasiados intentos -> 429")
    void solicitarDemasiadosIntentos() throws Exception {
        doThrow(TooManyRequestsException.builder().message("x").build())
                .when(authService).solicitarRecuperacionContrasena(anyString());

        solicitar("{\"email\":\"vecina@example.com\"}").andExpect(status().isTooManyRequests());
    }

    // ------------------------------------------------------------------ paso 2: confirmar

    @Test
    @DisplayName("Confirmar: código de 6 dígitos y contraseña válida -> 200 y se pasa todo al servicio")
    void confirmarOk() throws Exception {
        confirmar(confirmacion("123456", "Nueva-clave-1")).andExpect(status().isOk());
        verify(authService).confirmarRecuperacionContrasena("vecina@example.com", "123456", "Nueva-clave-1");
    }

    @Test
    @DisplayName("Confirmar: un código que no tiene 6 caracteres o una contraseña corta -> 400 sin llamar a Cognito")
    void confirmarEntradaInvalida() throws Exception {
        confirmar(confirmacion("12345", "Nueva-clave-1")).andExpect(status().isBadRequest());
        confirmar(confirmacion("1234567", "Nueva-clave-1")).andExpect(status().isBadRequest());
        confirmar(confirmacion("123456", "corta")).andExpect(status().isBadRequest());
        confirmar("{\"email\":\"vecina@example.com\"}").andExpect(status().isBadRequest());
        verify(authService, never()).confirmarRecuperacionContrasena(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Confirmar: código incorrecto o vencido -> 400 con un mensaje claro")
    void confirmarCodigoMalo() throws Exception {
        doThrow(CodeMismatchException.builder().message("x").build())
                .when(authService).confirmarRecuperacionContrasena(anyString(), anyString(), anyString());
        confirmar(confirmacion("000000", "Nueva-clave-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Código de verificación inválido o expirado"));

        doThrow(ExpiredCodeException.builder().message("x").build())
                .when(authService).confirmarRecuperacionContrasena(anyString(), anyString(), anyString());
        confirmar(confirmacion("000000", "Nueva-clave-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El código de verificación ha expirado"));
    }

    @Test
    @DisplayName("Confirmar: una contraseña que Cognito rechaza por su política -> 400")
    void confirmarPasswordDebil() throws Exception {
        doThrow(InvalidPasswordException.builder().message("x").build())
                .when(authService).confirmarRecuperacionContrasena(anyString(), anyString(), anyString());

        confirmar(confirmacion("123456", "sinmayusculas1")).andExpect(status().isBadRequest());
    }
}
