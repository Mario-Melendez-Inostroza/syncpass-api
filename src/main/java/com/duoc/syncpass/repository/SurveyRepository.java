package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.Survey;
import com.duoc.syncpass.sync.dto.CommentDto;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SurveyRepository extends JpaRepository<Survey, Long> {

    Optional<Survey> findByUuid(String uuid);

    Optional<Survey> findByAsistenciaId(Long asistenciaId);

    // --- Resumen de un evento (null cuando no hay encuestas) ---

    @Query("select count(e) from Survey e where e.asistencia.evento.id = :eventoId")
    long contarPorEvento(@Param("eventoId") Long eventoId);

    @Query("select avg(e.satisfaccion) from Survey e where e.asistencia.evento.id = :eventoId")
    Double promedioSatisfaccion(@Param("eventoId") Long eventoId);

    /** Los comentarios de un evento, los más recientes primero. Sin vacíos y sin nada que identifique al asistente. */
    @Query("select new com.duoc.syncpass.sync.dto.CommentDto(e.satisfaccion, e.utilidad, e.comentarios, e.enviadaEn) "
            + "from Survey e where e.asistencia.evento.id = :eventoId and e.comentarios is not null "
            + "and trim(e.comentarios) <> '' order by e.enviadaEn desc")
    List<CommentDto> comentariosPorEvento(@Param("eventoId") Long eventoId, Pageable limite);

    @Query("select avg(e.utilidad) from Survey e where e.asistencia.evento.id = :eventoId")
    Double promedioUtilidad(@Param("eventoId") Long eventoId);
}
