package com.duoc.syncpass.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Acepta solo los <b>access tokens</b> de Cognito emitidos para esta aplicación.
 *
 * <p>Cognito firma con las mismas claves el access token y el id token, así que sin esta regla un <i>id token</i>
 * (que solo sirve para saber quién es el usuario) también se aceptaba como credencial de la API.
 *
 * <ul>
 *   <li><b>{@code token_use}</b> debe ser {@code access}. El id token trae {@code id}.</li>
 *   <li><b>{@code client_id}</b> debe ser el App Client de esta API. El access token de Cognito no lleva {@code aud};
 *       su equivalente es {@code client_id}. Si no hay un client configurado, no se comprueba.</li>
 * </ul>
 *
 * El emisor ({@code iss}), la firma y la caducidad los valida {@code JwtValidators.createDefaultWithIssuer}.
 */
public class AccessTokenValidator implements OAuth2TokenValidator<Jwt> {

    static final String CLAIM_TOKEN_USE = "token_use";
    static final String CLAIM_CLIENT_ID = "client_id";
    static final String TOKEN_USE_ACCESS = "access";

    private final String clientIdEsperado;

    /** @param clientIdEsperado App Client de Cognito de esta API; vacío o nulo desactiva solo la comprobación de {@code client_id}. */
    public AccessTokenValidator(String clientIdEsperado) {
        this.clientIdEsperado = clientIdEsperado;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (!TOKEN_USE_ACCESS.equals(jwt.getClaimAsString(CLAIM_TOKEN_USE))) {
            return fallo("Solo se aceptan access tokens de Cognito (token_use=access)");
        }
        if (clientIdEsperado != null && !clientIdEsperado.isBlank()
                && !clientIdEsperado.equals(jwt.getClaimAsString(CLAIM_CLIENT_ID))) {
            return fallo("El token no fue emitido para esta aplicación (client_id)");
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static OAuth2TokenValidatorResult fallo(String descripcion) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", descripcion, null));
    }
}
