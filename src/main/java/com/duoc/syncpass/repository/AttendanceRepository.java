package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.Attendance;
import com.duoc.syncpass.model.enums.ValidationStatus;
import com.duoc.syncpass.sync.dto.AttendanceRowDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByUuid(String uuid);

    Optional<Attendance> findByEventoIdAndAsistenteId(Long eventoId, Long asistenteId);

    // --- Resumen / quórum de un evento ---

    long countByEventoId(Long eventoId);

    boolean existsByEventoId(Long eventoId);

    boolean existsByAsistenteId(Long asistenteId);

    long countByAsistenteId(Long asistenteId);

    /** Personas distintas marcadas en cualquier evento. */
    @Query("select count(distinct a.asistente.id) from Attendance a")
    long asistentesUnicosGeneral();

    /** Personas distintas marcadas en los eventos de un proyecto. */
    @Query("select count(distinct a.asistente.id) from Attendance a where a.evento.proyecto.id = :proyectoId")
    long asistentesUnicosDeProyecto(@Param("proyectoId") Long proyectoId);

    long countByEventoIdAndEstadoValidacion(Long eventoId, ValidationStatus estado);

    @Query("select min(a.marcadoEn) from Attendance a where a.evento.id = :eventoId")
    Instant primeraMarcacion(@Param("eventoId") Long eventoId);

    @Query("select max(a.marcadoEn) from Attendance a where a.evento.id = :eventoId")
    Instant ultimaMarcacion(@Param("eventoId") Long eventoId);

    // --- Reporte de asistencia de un evento (CSV) ---

    /**
     * Una fila por asistencia, con su encuesta si la hay. Proyecta solo lo que el reporte necesita: no incluye
     * quién registró (registradoPorSub), coordenadas del asistente ni comentarios (caso §5.1).
     */
    @Query("select new com.duoc.syncpass.sync.dto.AttendanceRowDto(s.codigo, s.tipo, s.estadoInscripcion, "
            + "a.marcadoEn, a.estadoValidacion, a.distanciaMetros, e.satisfaccion, e.utilidad) "
            + "from Attendance a join a.asistente s left join Survey e on e.asistencia = a "
            + "where a.evento.id = :eventoId order by a.marcadoEn, a.id")
    List<AttendanceRowDto> filasPorEvento(@Param("eventoId") Long eventoId);
}
