package com.duoc.syncpass.model;

import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ParticipantType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Participante de un evento (caso §3.2).
 *
 * Deliberadamente SIN nombre, email, teléfono ni documento: el caso exige un "identificador
 * sintético/ficticio" y prohíbe datos personales reales (§5.1). Al no existir las columnas, no se puede
 * guardar un dato personal ni por error.
 */
@Entity
@Table(name = "asistentes")
@Getter
@Setter
public class Attendee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador sintético, p. ej. "ASI-0001". */
    @Column(name = "codigo", nullable = false, unique = true, length = 40)
    private String codigo;

    /**
     * Identificador generado por el teléfono para un asistente dado de alta en terreno. NULL en los que carga
     * el servidor. Es la clave de idempotencia del alta (V3).
     */
    @Column(name = "uuid", length = 36, unique = true)
    private String uuid;

    /**
     * 'sub' de Cognito de la cuenta de este asistente, si se registró él mismo (V5). NULL en los que carga el
     * servidor o da de alta un monitor. Es solo el vínculo: el correo y la contraseña viven en Cognito.
     */
    @Column(name = "usuario_sub", length = 64, unique = true)
    private String usuarioSub;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private ParticipantType tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_inscripcion", nullable = false, length = 20)
    private EnrollmentStatus estadoInscripcion;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @PrePersist
    @PreUpdate
    void marcarActualizacion() {
        this.actualizadoEn = Instant.now();
    }
}
