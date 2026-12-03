package com.duoc.syncpass.attendee.service;

import com.duoc.syncpass.attendee.dto.AttendeeCreateRequest;
import com.duoc.syncpass.attendee.dto.AttendeeUpdateRequest;
import com.duoc.syncpass.attendee.dto.AttendeeRowDto;
import com.duoc.syncpass.exception.ConflictException;
import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.repository.AttendanceRepository;
import com.duoc.syncpass.repository.AttendeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Lista de asistentes que gestiona el Docente / Coordinador(a) (caso §3.1, §3.2). Sin datos personales: cada asistente
 * es un código sintético y un tipo (caso §5.1). El código lo genera el servidor, nunca el cliente.
 */
@Service
public class AttendeeService {

    static final String PREFIJO_CODIGO = "INS-";

    private final AttendeeRepository asistenteRepository;
    private final AttendanceRepository asistenciaRepository;

    public AttendeeService(AttendeeRepository asistenteRepository, AttendanceRepository asistenciaRepository) {
        this.asistenteRepository = asistenteRepository;
        this.asistenciaRepository = asistenciaRepository;
    }

    @Transactional(readOnly = true)
    public List<AttendeeRowDto> listar() {
        return asistenteRepository.listarConAsistencias();
    }

    /**
     * Crea [cantidad] inscritos con el mismo tipo e inscripción. El código es "INS-" + el id con ceros (INS-000123): se
     * conoce después de insertar, así que nace con un código provisional único y se corrige en la misma transacción.
     * El prefijo propio evita chocar con los códigos del catálogo de demostración (DEMO-…) y los de terreno (TER-…).
     */
    @Transactional
    public List<AttendeeRowDto> crear(AttendeeCreateRequest req) {
        int cantidad = req.getCantidad() != null ? req.getCantidad() : 1;
        EnrollmentStatus inscripcion = req.getEstadoInscripcion() != null ? req.getEstadoInscripcion() : EnrollmentStatus.INSCRITO;

        List<AttendeeRowDto> creados = new ArrayList<>(cantidad);
        for (int i = 0; i < cantidad; i++) {
            Attendee a = new Attendee();
            a.setCodigo("TMP-" + UUID.randomUUID());
            a.setTipo(req.getTipo());
            a.setEstadoInscripcion(inscripcion);
            a = asistenteRepository.saveAndFlush(a);
            a.setCodigo(String.format("%s%06d", PREFIJO_CODIGO, a.getId()));
            a = asistenteRepository.saveAndFlush(a);
            creados.add(new AttendeeRowDto(a.getId(), a.getCodigo(), a.getTipo(), a.getEstadoInscripcion(), 0, false));
        }
        return creados;
    }

    @Transactional
    public AttendeeRowDto actualizar(Long id, AttendeeUpdateRequest req) {
        Attendee a = buscar(id);
        a.setTipo(req.getTipo());
        a.setEstadoInscripcion(req.getEstadoInscripcion());
        a = asistenteRepository.saveAndFlush(a);
        return new AttendeeRowDto(a.getId(), a.getCodigo(), a.getTipo(), a.getEstadoInscripcion(),
                contarAsistencias(a), a.getUuid() != null);
    }

    /** Quien ya fue marcado en algún evento no se elimina: se perdería evidencia de terreno (caso §4.1). */
    @Transactional
    public void eliminar(Long id) {
        Attendee a = buscar(id);
        if (asistenciaRepository.existsByAsistenteId(id)) {
            throw new ConflictException("El asistente ya tiene asistencias registradas y no se puede eliminar");
        }
        asistenteRepository.delete(a);
    }

    private Attendee buscar(Long id) {
        return asistenteRepository.findById(id)
                .orElseThrow(() -> new RecordNotFoundException("El asistente no existe"));
    }

    private long contarAsistencias(Attendee a) {
        return asistenciaRepository.countByAsistenteId(a.getId());
    }
}
